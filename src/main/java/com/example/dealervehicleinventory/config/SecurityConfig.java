package com.example.dealervehicleinventory.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityConfigurerAdapter;

@Configuration
@EnableWebSecurity
public class SecurityConfig extends WebSecurityConfigurerAdapter {

    public static final String GLOBAL_ADMIN_ROLE = "GLOBAL_ADMIN";
    
    @Override
    protected void configure(HttpSecurity http) throws Exception {
        http
            .csrf().disable()
            .authorizeRequests()
                .antMatchers("/admin/**").hasRole(GLOBAL_ADMIN_ROLE)
                .antMatchers("/dealers/**").authenticated()
                .antMatchers("/vehicles/**").authenticated()
                .anyRequest().permitAll()
            .and()
            .httpBasic(); // Use basic authentication
    }
}