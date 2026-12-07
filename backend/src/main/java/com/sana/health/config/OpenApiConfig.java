package com.sana.health.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME_NAME = "bearerAuth";

    @Bean
    public OpenAPI sanaOpenAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("Sana Smart Clinic API")
                .version("1.0.0")
                .description("REST API + WebSocket STOMP медицинской платформы Sana: JWT + 2FA (TOTP RFC 6238), электронная медкарта (EMR), запись со слотами и Optimistic Locking, Allergy Guard, PDF-рецепты с QR-верификацией и ИИ-триаж Sana AI.")
                .contact(new Contact().name("Sana Clinic Engineering").email("support@sana.app")))
            .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME_NAME))
            .components(new Components()
                .addSecuritySchemes(SECURITY_SCHEME_NAME,
                    new SecurityScheme()
                        .name(SECURITY_SCHEME_NAME)
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("Вставьте JWT токен, полученный из /api/v1/auth/login")));
    }
}
