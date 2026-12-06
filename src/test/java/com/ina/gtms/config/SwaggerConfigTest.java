package com.ina.gtms.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SwaggerConfigTest {

    @Test
    void testOpenAPIMetadataAndSecurity() {
        SwaggerConfig config = new SwaggerConfig();
        OpenAPI openAPI = config.openAPI();

        Info info = openAPI.getInfo();
        assertNotNull(info, "Info should not be null");
        assertEquals("InaPay GTMS REST API", info.getTitle());
        assertEquals("InaPay GTMS REST APIs.", info.getDescription());
        assertEquals("1.0", info.getVersion());

        List<SecurityRequirement> securityRequirements = openAPI.getSecurity();
        assertNotNull(securityRequirements);
        assertFalse(securityRequirements.isEmpty());
        assertTrue(securityRequirements.getFirst().containsKey("Bearer Authentication"));

        Map<String, SecurityScheme> schemes = openAPI.getComponents().getSecuritySchemes();
        assertNotNull(schemes);
        assertTrue(schemes.containsKey("Bearer Authentication"));

        SecurityScheme scheme = schemes.get("Bearer Authentication");
        assertEquals(SecurityScheme.Type.HTTP, scheme.getType());
        assertEquals("bearer", scheme.getScheme());
        assertEquals("JWT", scheme.getBearerFormat());
    }
}