package com.example.dealervehicleinventory.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import javax.sql.DataSource;

/**
 * Configures a TenantRoutingDataSource as the primary DataSource.
 * The routing DataSource delegates to tenant-specific DataSources created on demand.
 */
@Configuration
public class DataSourceConfig {

    private final TenantDataSourceProvider provider;

    @Autowired
    public DataSourceConfig(TenantDataSourceProvider provider) {
        this.provider = provider;
    }

    @Bean
    @Primary
    public DataSource dataSource() {
        TenantRoutingDataSource routingDataSource = new TenantRoutingDataSource();

        // let the provider know about the routing datasource so newly created
        // tenant datasources can be registered immediately
        provider.setRoutingDataSource(routingDataSource);

        // create a default datasource bound to the 'inventory' DB or any default tenant if needed
        DataSource defaultDs = provider.getDataSourceForTenant("inventory");

        routingDataSource.setDefaultDataSource(defaultDs);
        // also register the default DS under the 'inventory' key
        routingDataSource.addDataSource("inventory", defaultDs);

        return routingDataSource;
    }
}
