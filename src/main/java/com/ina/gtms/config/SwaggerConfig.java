package com.ina.gtms.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.Serializable;

@Configuration
class SwaggerConfig implements Serializable {

        @Bean
        public OpenAPI openAPI() {
            return new OpenAPI().addSecurityItem(new SecurityRequirement().addList("Bearer Authentication"))
                    .components(new Components().addSecuritySchemes("Bearer Authentication", createAPIKeyScheme()))
                    .info(new Info().title("InaPay GTMS REST API")
                            .description("InaPay GTMS REST APIs.")
                            .version("1.0"));
        }

        private SecurityScheme createAPIKeyScheme() {
            return new SecurityScheme().type(SecurityScheme.Type.HTTP)
                    .bearerFormat("JWT")
                    .scheme("bearer");
        }
}