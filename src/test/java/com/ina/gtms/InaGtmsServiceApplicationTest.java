package com.ina.gtms;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest
@ActiveProfiles("local")
class InaGtmsServiceApplicationTest {

    @DynamicPropertySource
    static void dynamicProperties(DynamicPropertyRegistry registry) {
        registry.add("KEYCLOAK_AUTH_ISSUER", () -> "https://keyauth.inapayments.com:8443/realms/InaPayments");
        registry.add("KEYCLOAK_CERTS_URL", () -> "https://keyauth.inapayments.com:8443/realms/InaPayments/protocol/openid-connect/certs");

    }

    @Test
    void contextLoads() {
        //
    }
}
