package com.kovian.api.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(name = "kovian.api-docs.enabled", havingValue = "true")
public class OpenApiConfiguration {
    private static final String BEARER_SCHEME = "bearerAuth";

    @Bean
    OpenAPI kovianOpenAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("KOVIAN API")
                .version("v1")
                .description("API da plataforma SaaS multiempresa KOVIAN. Endpoints de negócio são protegidos por autenticação e autorização por workspace.")
                .contact(new Contact().name("Equipe KOVIAN")))
            .components(new Components().addSecuritySchemes(BEARER_SCHEME,
                new SecurityScheme()
                    .type(SecurityScheme.Type.HTTP)
                    .scheme("bearer")
                    .bearerFormat("JWT")))
            .addSecurityItem(new SecurityRequirement().addList(BEARER_SCHEME));
    }
}
