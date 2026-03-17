package com.example.dealervehicleinventory.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Creates and caches DataSource instances per tenant using a URL template.
 */
@Component
public class TenantDataSourceProvider {

    @Value("${spring.datasource.url-template}")
    private String urlTemplate;

    @Value("${spring.datasource.username}")
    private String username;

    @Value("${spring.datasource.password}")
    private String password;

    @Value("${spring.datasource.driver-class-name}")
    private String driverClassName;

    private final Map<String, DataSource> dataSources = new ConcurrentHashMap<>();

    // Optional routing datasource to register newly created datasources so the router
    // is aware of them immediately without server restart.
    private TenantRoutingDataSource routingDataSource;

    public void setRoutingDataSource(TenantRoutingDataSource routingDataSource) {
        this.routingDataSource = routingDataSource;
        // register any already-created datasources into routing (if any)
        for (Map.Entry<String, DataSource> e : dataSources.entrySet()) {
            if (this.routingDataSource != null) {
                this.routingDataSource.addDataSource(e.getKey(), e.getValue());
            }
        }
    }

    public DataSource getDataSourceForTenant(String tenantId) {
        return dataSources.computeIfAbsent(tenantId, id -> {
            DataSource ds = createDataSourceForTenant(id);
            if (routingDataSource != null) {
                routingDataSource.addDataSource(id, ds);
            }
            return ds;
        });
    }

    /**
     * Create a DataSource for the tenant and register it with the routing datasource.
     * Useful when provisioning a new tenant DB and you want the router to be able to
     * route immediately.
     */
    public DataSource createAndRegister(String tenantId) {
        DataSource ds = createDataSourceForTenant(tenantId);
        dataSources.put(tenantId, ds);
        if (routingDataSource != null) {
            routingDataSource.addDataSource(tenantId, ds);
        }
        return ds;
    }

    public void unregister(String tenantId) {
        DataSource ds = dataSources.remove(tenantId);
        if (routingDataSource != null) {
            routingDataSource.removeDataSource(tenantId);
        }
        if (ds instanceof HikariDataSource) {
            ((HikariDataSource) ds).close();
        }
    }

    private DataSource createDataSourceForTenant(String tenantId) {
        String url = String.format(urlTemplate, tenantId);
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(url);
        config.setUsername(username);
        config.setPassword(password);
        config.setDriverClassName(driverClassName);
        // small pool for tenant-specific datasource
        config.setMaximumPoolSize(5);
        return new HikariDataSource(config);
    }
}
