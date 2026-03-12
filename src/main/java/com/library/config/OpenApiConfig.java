package com.library.config;

import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@SecurityScheme(
    name = "bearerAuth",
    type = SecuritySchemeType.HTTP,
    scheme = "bearer",
    bearerFormat = "JWT"
)
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("Library API")
                .description("""
                    Production-grade Spring Boot API demonstrating:
                    - JWT Authentication (filter layer, not controller)
                    - Role-based Authorization (@PreAuthorize)
                    - Resource ownership checks
                    - Rate limiting (Bucket4j token bucket)
                    - Audit logging (AOP aspect)
                    - N+1 prevention (JOIN FETCH)
                    - Paginated list endpoints
                    - Global exception handling
                    - Async processing (email/audit)
                    """)
                .version("1.0.0")
                .contact(new Contact().name("Library Team").email("api@library.com")));
    }
}
