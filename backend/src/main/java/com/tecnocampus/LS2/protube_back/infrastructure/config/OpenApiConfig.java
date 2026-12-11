package com.tecnocampus.LS2.protube_back.infrastructure.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI description of the REST API, served by springdoc at {@code /v3/api-docs} and shown by Swagger UI at
 * {@code /swagger-ui.html}. Endpoints that need a signed-in user reference the {@value #SESSION} scheme: the
 * {@code JSESSIONID} cookie that {@code POST /api/auth/login} or {@code /register} sets (docs/decisions.md D2).
 */
@Configuration
public class OpenApiConfig {

    /** Name of the security scheme used by {@code @SecurityRequirement} on the controllers. */
    public static final String SESSION = "session";

    @Bean
    public OpenAPI proTubeOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("ProTube API")
                        .version("1.0")
                        .description("""
                                REST API of ProTube: users register, upload, watch and comment on videos.

                                **How to try the protected endpoints:** call `POST /api/auth/login` (or \
                                `/register`) from this page. The browser keeps the `JSESSIONID` cookie, so the \
                                next calls go with the session. Errors are JSON: `{"message": "..."}`, plus \
                                `errors` (field → message) for validation errors.

                                Video files, thumbnails and metadata are served as static files under `/media/**`, \
                                outside this API."""))
                .components(new Components().addSecuritySchemes(SESSION, new SecurityScheme()
                        .type(SecurityScheme.Type.APIKEY)
                        .in(SecurityScheme.In.COOKIE)
                        .name("JSESSIONID")
                        .description("Server session cookie set by login or register.")))
                // Sign out is handled by the Spring Security filter chain (SecurityConfig), not by a controller,
                // so springdoc can't find it: it is described here.
                .path("/api/auth/logout", new PathItem().post(new Operation()
                        .addTagsItem("Authentication")
                        .summary("Sign out")
                        .description("Ends the session. The JSESSIONID cookie stops being valid.")
                        .operationId("logout")
                        .addSecurityItem(new SecurityRequirement().addList(SESSION))
                        .responses(new ApiResponses()
                                .addApiResponse("204", new ApiResponse().description("Signed out")))));
    }
}
