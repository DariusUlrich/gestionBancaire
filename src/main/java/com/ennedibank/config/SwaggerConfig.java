package com.ennedibank.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration Swagger UI pour la documentation de l'API
 */
@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("ENNEDI-BANK API")
                .description("API REST complète pour la plateforme bancaire ENNEDI-BANK. " +
                    "Gérez les comptes, transactions, utilisateurs et audits.")
                .version("1.0.0")
                .contact(new Contact()
                    .name("Équipe ENNEDI-BANK")
                    .email("dev@ennedi-bank.com")
                    .url("https://ennedi-bank.com"))
                .license(new License()
                    .name("Propriétaire")
                    .url("https://ennedi-bank.com/license"))
            )
            // Configuration JWT dans Swagger
            .addSecurityItem(new SecurityRequirement().addList("Bearer Authentication"))
            .components(new Components()
                .addSecuritySchemes("Bearer Authentication", new SecurityScheme()
                    .type(SecurityScheme.Type.HTTP)
                    .bearerFormat("JWT")
                    .scheme("bearer")
                    .description("Entrez le token JWT obtenu lors de la connexion. " +
                        "Format : 'Bearer {token}'")
                )
            );
    }
}
