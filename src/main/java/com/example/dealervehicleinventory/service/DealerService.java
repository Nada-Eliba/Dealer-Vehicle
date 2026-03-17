package com.example.dealervehicleinventory.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.example.dealervehicleinventory.dto.DealerDto;
import com.example.dealervehicleinventory.exception.CrossTenantAccessException;
import com.example.dealervehicleinventory.exception.TenantMissingException;
import com.example.dealervehicleinventory.model.Dealer;
import com.example.dealervehicleinventory.model.Dealer.SubscriptionType;
import com.example.dealervehicleinventory.repository.DealerRepository;
import com.example.dealervehicleinventory.util.TenantContext;

import org.springframework.beans.factory.annotation.Value;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import com.example.dealervehicleinventory.config.TenantDataSourceProvider;

@Service
public class DealerService {

    @Autowired
    private DealerRepository dealerRepository;

    @Value("${spring.datasource.url}")
    private String adminDatasourceUrl;

    @Value("${spring.datasource.username}")
    private String dbAdminUsername;

    @Value("${spring.datasource.password}")
    private String dbAdminPassword;

    @Value("${spring.datasource.url-template}")
    private String dbUrlTemplate;

    @Autowired
    private TenantDataSourceProvider tenantDataSourceProvider;

    public Dealer createDealer(DealerDto dealerDto) {
        Dealer dealer = new Dealer();
        dealer.setId(UUID.randomUUID());
    // generate a tenant-specific database name for this dealer
    String tenantDbName = "dealer_" + dealer.getId().toString().replaceAll("-", "");
    // store the dealer's id as the tenantId in the central registry (matches DB UUID column)
    dealer.setTenantId(dealer.getId());
        dealer.setName(dealerDto.getName());
        dealer.setEmail(dealerDto.getEmail());
        if (dealerDto.getSubscriptionType() != null) {
            dealer.setSubscriptionType(Dealer.SubscriptionType.valueOf(dealerDto.getSubscriptionType()));
        } else {
            dealer.setSubscriptionType(Dealer.SubscriptionType.BASIC);
        }
        // 1) persist a registry entry in the central/default DB (inventory)
        // Ensure routing uses the default 'inventory' datasource by clearing any tenant context
        String previousTenant = TenantContext.getCurrentTenant();
        try {
            TenantContext.setCurrentTenant("inventory");
            dealerRepository.save(dealer);
        } finally {
            // restore previous tenant (if any)
            if (previousTenant == null) TenantContext.clear(); else TenantContext.setCurrentTenant(previousTenant);
        }

        // 2) create tenant database and tables, and insert the dealer record into the tenant DB
        createTenantDatabaseAndSchema(tenantDbName, dealer);

        return dealer;
    }

    /**
     * Creates the tenant database and the required tables, then inserts the dealer record.
     */
    private void createTenantDatabaseAndSchema(String tenantDbName, Dealer dealer) {
        // Connect to admin DB (adminDatasourceUrl) to issue CREATE DATABASE
        java.sql.Connection adminConn = null;
        java.sql.Statement stmt = null;
        try {
            java.sql.DriverManager.setLoginTimeout(10);
            adminConn = java.sql.DriverManager.getConnection(adminDatasourceUrl, dbAdminUsername, dbAdminPassword);
            stmt = adminConn.createStatement();
            // CREATE DATABASE cannot run inside a transaction block in Postgres, so execute directly
            String createDbSql = "CREATE DATABASE \"" + tenantDbName + "\"";
            try {
                stmt.executeUpdate(createDbSql);
            } catch (java.sql.SQLException e) {
                // If database already exists, ignore the error, otherwise rethrow
                if (e.getSQLState() != null && e.getMessage().contains("already exists")) {
                    // ignore
                } else {
                    throw e;
                }
            }
        } catch (java.sql.SQLException ex) {
            throw new RuntimeException("Failed to create tenant database: " + tenantDbName, ex);
        } finally {
            try {
                if (stmt != null) stmt.close();
                if (adminConn != null) adminConn.close();
            } catch (java.sql.SQLException ignored) {}
        }

        // Now create and register a tenant DataSource, run Flyway migrations against it,
        // and then insert the dealer record into the tenant DB.
        DataSource tenantDs = null;
        try {
            tenantDs = tenantDataSourceProvider.createAndRegister(tenantDbName);

            // Run Flyway migrations for this tenant
            Flyway flyway = Flyway.configure()
                    .dataSource(tenantDs)
                    .locations("classpath:db/migration/tenants")
                    .load();
            flyway.migrate();

            // Insert the dealer record using the tenant DataSource
            try (Connection tconn = tenantDs.getConnection()) {
                tconn.setAutoCommit(true);
                String insertSql = "INSERT INTO dealer (id, name, email, subscription_type) VALUES (?, ?, ?, ?)";
                try (PreparedStatement ps = tconn.prepareStatement(insertSql)) {
                    ps.setObject(1, dealer.getId());
                    ps.setString(2, dealer.getName());
                    ps.setString(3, dealer.getEmail());
                    ps.setString(4, dealer.getSubscriptionType() != null ? dealer.getSubscriptionType().name() : null);
                    ps.executeUpdate();
                }
            }

        } catch (FlywayException | SQLException ex) {
            // On failure, unregister and close the tenant DataSource to avoid leaking pools
            if (tenantDs != null) {
                try {
                    tenantDataSourceProvider.unregister(tenantDbName);
                } catch (Exception ignored) {}
            }
            throw new RuntimeException("Failed to initialize tenant schema for: " + tenantDbName, ex);
        }
    }

    public Optional<Dealer> getDealerById(UUID id) {
        return dealerRepository.findById(id)
                .filter(dealer -> dealer.getTenantId() != null && dealer.getTenantId().toString().equals(TenantContext.getCurrentTenant()));
    }
    public List<Dealer> getAllDealers() {
        return dealerRepository.findAll().stream()
                .filter(dealer -> dealer.getTenantId() != null && dealer.getTenantId().toString().equals(TenantContext.getCurrentTenant()))
                .collect(Collectors.toList());
    }

    public Dealer updateDealer(UUID id, DealerDto dealerDto) {
        Dealer dealer = dealerRepository.findById(id)
                .orElseThrow(() -> new TenantMissingException("Dealer not found"));
        
        if (dealer.getTenantId() == null || !dealer.getTenantId().toString().equals(TenantContext.getCurrentTenant())) {
            throw new CrossTenantAccessException("Access denied to dealer");
        }

        dealer.setName(dealerDto.getName());
        dealer.setName(dealerDto.getName());
        dealer.setEmail(dealerDto.getEmail());
        if (dealerDto.getSubscriptionType() != null) {
            dealer.setSubscriptionType(Dealer.SubscriptionType.valueOf(dealerDto.getSubscriptionType()));
        } else {
            dealer.setSubscriptionType(null);
        }
        return dealerRepository.save(dealer);
    }

    public void deleteDealer(UUID id) {
        Dealer dealer = dealerRepository.findById(id)
                .orElseThrow(() -> new TenantMissingException("Dealer not found"));
        
        if (dealer.getTenantId() == null || !dealer.getTenantId().toString().equals(TenantContext.getCurrentTenant())) {
            throw new CrossTenantAccessException("Access denied to dealer");
        }

        dealerRepository.delete(dealer);
    }

    public Map<SubscriptionType, Long> getDealersCountBySubscription() {
        // Loop through all tenant databases (named like 'dealer_%') and count dealer subscription types
        Map<SubscriptionType, Long> result = new java.util.LinkedHashMap<>();
        for (SubscriptionType st : SubscriptionType.values()) {
            result.put(st, 0L);
        }

        // Query the Postgres cluster for databases that follow the tenant naming convention
        String listDbsSql = "SELECT datname FROM pg_database WHERE datistemplate = false AND datname LIKE 'dealer_%'";
        try (Connection adminConn = DriverManager.getConnection(adminDatasourceUrl, dbAdminUsername, dbAdminPassword);
             PreparedStatement ps = adminConn.prepareStatement(listDbsSql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String tenantDb = rs.getString(1);
                String tenantUrl = String.format(dbUrlTemplate, tenantDb);

                // For each tenant DB, query its dealer table for subscription_type
                try (Connection tconn = DriverManager.getConnection(tenantUrl, dbAdminUsername, dbAdminPassword);
                     PreparedStatement ps2 = tconn.prepareStatement("SELECT subscription_type FROM dealer");
                     ResultSet trs = ps2.executeQuery()) {

                    while (trs.next()) {
                        String sub = trs.getString(1);
                        if (sub == null) continue;
                        try {
                            SubscriptionType st = SubscriptionType.valueOf(sub);
                            result.put(st, result.getOrDefault(st, 0L) + 1L);
                        } catch (IllegalArgumentException ignored) {
                            // unknown subscription value - skip
                        }
                    }

                } catch (SQLException e) {
                    // If a tenant DB is unreachable or missing the table, skip it but continue counting others
                    // (could log this in real code)
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Failed to list tenant databases for counting", e);
        }

        return result;
    }
}