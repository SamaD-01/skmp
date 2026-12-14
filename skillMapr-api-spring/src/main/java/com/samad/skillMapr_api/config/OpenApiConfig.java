package com.samad.skillMapr_api.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.servers.Server;

@Configuration
@SecurityScheme(
    name = "Bearer Authentication",
    type = SecuritySchemeType.HTTP,
    bearerFormat = "JWT",
    scheme = "bearer",
    description = "JWT token required for accessing protected endpoints. " +
                 "Obtain token through /api/auth/login or /api/auth/company/login endpoints."
)
public class OpenApiConfig {
    
    @Bean
    public OpenAPI skillMaprOpenAPI() {
        return new OpenAPI()
            .openapi("3.0.3")
            .info(new Info()
                .title("SkillMapr API")
                .version("1.0.0")
                .description("Comprehensive API documentation for the SkillMapr skills management platform. " +
                           "This API provides endpoints for user authentication, company management, project management, " +
                           "skills tracking, experience management, and file operations.")
                .contact(new Contact()
                    .name("Samad Ajja")
                    .email("abdessamad.ajja00@gmail.com")
                    .url("https://github.com/samad-ajja"))
                .license(new License()
                    .name("MIT License")
                    .url("https://opensource.org/licenses/MIT")))
            .addServersItem(new Server()
                .url("http://localhost:8080")
                .description("Development Server"))
            .addServersItem(new Server()
                .url("https://api.skillmapr.com")
                .description("Production Server"))
            .addSecurityItem(new SecurityRequirement().addList("Bearer Authentication"))
            .components(new Components()
                .addSecuritySchemes("Bearer Authentication",
                    new io.swagger.v3.oas.models.security.SecurityScheme()
                        .type(io.swagger.v3.oas.models.security.SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("JWT token required for accessing protected endpoints")));
    }
}
