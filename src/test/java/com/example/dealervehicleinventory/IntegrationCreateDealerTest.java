package com.example.dealervehicleinventory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.ResponseEntity;
import java.util.Map;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {"spring.security.user.name=dev", "spring.security.user.password=devpw"})
public class IntegrationCreateDealerTest {

    @Autowired
    private TestRestTemplate restTemplate;

    private static String createdTenantDb = null;

    @Test
    public void testCreateDealerCreatesTenantDbAndTables() throws Exception {
        // prepare request payload with unique email
        String uniqueEmail = "int+" + java.util.UUID.randomUUID().toString().substring(0,8) + "@example.com";
        Map<String, Object> payload = Map.of(
                "name", "Integration Dealer",
                "email", uniqueEmail,
                "subscriptionType", "BASIC"
        );

    ResponseEntity<?> resp = restTemplate.withBasicAuth("dev", "devpw").postForEntity("/dealers", payload, Map.class);
    Assertions.assertTrue(resp.getStatusCode().is2xxSuccessful());
    @SuppressWarnings("unchecked")
    Map<String, Object> body = (Map<String, Object>) resp.getBody();
        Assertions.assertNotNull(body);
        Object idObj = body.get("id");
        Assertions.assertNotNull(idObj);
        String id = idObj.toString();
        // tenant DB name is constructed as dealer_<id-without-dashes>
        createdTenantDb = "dealer_" + id.replaceAll("-", "");
        String tenantUrl = String.format("jdbc:postgresql://localhost:5432/%s", createdTenantDb);

        // Use credentials from application.properties (default postgres/postgres)
        String user = System.getProperty("spring.datasource.username", "postgres");
        String pass = System.getProperty("spring.datasource.password", "postgres");

        try (Connection conn = DriverManager.getConnection(tenantUrl, user, pass);
             Statement st = conn.createStatement()) {
            // Check dealer table exists
            ResultSet rs = st.executeQuery("SELECT to_regclass('public.dealer')");
            rs.next();
            String reg = rs.getString(1);
            Assertions.assertNotNull(reg, "dealer table should exist in tenant DB");

            // Check vehicle table exists
            ResultSet rs2 = st.executeQuery("SELECT to_regclass('public.vehicle')");
            rs2.next();
            String reg2 = rs2.getString(1);
            Assertions.assertNotNull(reg2, "vehicle table should exist in tenant DB");

            // Check the dealer row exists
            ResultSet rs3 = st.executeQuery("SELECT count(*) FROM dealer WHERE id = '" + id + "'");
            rs3.next();
            long count = rs3.getLong(1);
            Assertions.assertEquals(1L, count, "dealer table should contain the new dealer record");
        }
    }

    @AfterAll
    public static void cleanup() throws Exception {
        if (createdTenantDb != null) {
            // drop the created tenant DB to clean up
            try (Connection conn = DriverManager.getConnection("jdbc:postgresql://localhost:5432/inventory", "postgres", "postgres");
                 Statement st = conn.createStatement()) {
                // terminate connections to allow drop
                st.execute("SELECT pg_terminate_backend(pid) FROM pg_stat_activity WHERE datname = '" + createdTenantDb + "' AND pid <> pg_backend_pid();");
                st.execute("DROP DATABASE IF EXISTS \"" + createdTenantDb + "\";");
            }
        }
    }
}
