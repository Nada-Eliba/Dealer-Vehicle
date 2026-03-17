package com.example.dealervehicleinventory.config;

import com.example.dealervehicleinventory.util.TenantContext;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.lang.Nullable;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Dynamic routing DataSource that holds a concurrent map of tenantId -> DataSource
 * and resolves the current tenant from TenantContext. This implementation allows
 * adding and removing tenant datasources at runtime without restarting the server.
 */
public class TenantRoutingDataSource implements DataSource {

    private final ConcurrentMap<String, DataSource> dataSources = new ConcurrentHashMap<>();
    private volatile DataSource defaultDataSource;

    public void setDefaultDataSource(DataSource ds) {
        this.defaultDataSource = ds;
    }

    public void addDataSource(String tenantId, DataSource ds) {
        dataSources.put(tenantId, ds);
    }

    public void removeDataSource(String tenantId) {
        DataSource ds = dataSources.remove(tenantId);
        if (ds instanceof HikariDataSource) {
            ((HikariDataSource) ds).close();
        }
    }

    @Nullable
    private DataSource resolveDataSource() {
        String tenant = TenantContext.getCurrentTenant();
        if (tenant == null) return defaultDataSource;
        DataSource ds = dataSources.get(tenant);
        return (ds != null) ? ds : defaultDataSource;
    }

    @Override
    public Connection getConnection() throws SQLException {
        DataSource ds = resolveDataSource();
        if (ds == null) throw new SQLException("No DataSource available for current tenant");
        return ds.getConnection();
    }

    @Override
    public Connection getConnection(String username, String password) throws SQLException {
        DataSource ds = resolveDataSource();
        if (ds == null) throw new SQLException("No DataSource available for current tenant");
        return ds.getConnection(username, password);
    }

    @Override
    public <T> T unwrap(Class<T> iface) throws SQLException {
        DataSource ds = (defaultDataSource != null) ? defaultDataSource : dataSources.values().stream().findFirst().orElse(null);
        if (ds == null) throw new SQLException("No target DataSource to unwrap");
        if (ds.isWrapperFor(iface)) return ds.unwrap(iface);
        throw new SQLException("DataSource is not a wrapper for " + iface.getName());
    }

    @Override
    public boolean isWrapperFor(Class<?> iface) throws SQLException {
        DataSource ds = (defaultDataSource != null) ? defaultDataSource : dataSources.values().stream().findFirst().orElse(null);
        return ds != null && ds.isWrapperFor(iface);
    }

    @Override
    public java.io.PrintWriter getLogWriter() throws SQLException {
        DataSource ds = defaultDataSource;
        if (ds == null) throw new SQLException("No default DataSource configured");
        return ds.getLogWriter();
    }

    @Override
    public void setLogWriter(java.io.PrintWriter out) throws SQLException {
        DataSource ds = defaultDataSource;
        if (ds == null) throw new SQLException("No default DataSource configured");
        ds.setLogWriter(out);
    }

    @Override
    public void setLoginTimeout(int seconds) throws SQLException {
        DataSource ds = defaultDataSource;
        if (ds == null) throw new SQLException("No default DataSource configured");
        ds.setLoginTimeout(seconds);
    }

    @Override
    public int getLoginTimeout() throws SQLException {
        DataSource ds = defaultDataSource;
        if (ds == null) throw new SQLException("No default DataSource configured");
        return ds.getLoginTimeout();
    }

    @Override
    public java.util.logging.Logger getParentLogger() throws SQLFeatureNotSupportedException {
        DataSource ds = defaultDataSource;
        if (ds instanceof javax.sql.CommonDataSource) {
            return ((javax.sql.CommonDataSource) ds).getParentLogger();
        }
        throw new SQLFeatureNotSupportedException("No default DataSource configured");
    }

    // Other methods from CommonDataSource can delegate to defaultDataSource when needed
}
