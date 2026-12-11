package com.tecnocampus.LS2.protube_back.infrastructure.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The OpenAPI document and Swagger UI are public and describe the REST API (springdoc, OpenApiConfig). The static
 * path pattern is the one of the prod profile (Docker), to check Swagger UI's own files are still served there.
 */
@SpringBootTest(properties = "spring.mvc.static-path-pattern=/media/**")
@AutoConfigureMockMvc
class ApiDocsTest {

    @Autowired
    MockMvc mockMvc;

    @Test
    void openApiDocumentDescribesTheApi() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("ProTube API"))
                .andExpect(jsonPath("$.components.securitySchemes.session.in").value("cookie"))
                .andExpect(jsonPath("$.components.securitySchemes.session.name").value("JSESSIONID"))
                .andExpect(jsonPath("$.paths", hasKey("/api/auth/login")))
                .andExpect(jsonPath("$.paths", hasKey("/api/videos")))
                .andExpect(jsonPath("$.paths", hasKey("/api/videos/{videoId}/comments")))
                .andExpect(jsonPath("$.paths", hasKey("/api/users/{id}")))
                .andExpect(jsonPath("$.paths", hasKey("/api/analytics")))
                .andExpect(jsonPath("$.paths", hasKey("/api/history")))
                // Handled by the security filter chain, added by hand in OpenApiConfig.
                .andExpect(jsonPath("$.paths['/api/auth/logout'].post.responses", hasKey("204")))
                // Not part of the API.
                .andExpect(jsonPath("$.paths", not(hasKey("/api/hello"))));
    }

    @Test
    void protectedEndpointsNeedTheSessionAndPublicOnesDont() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$.paths['/api/analytics'].get.security[0]", hasKey("session")))
                .andExpect(jsonPath("$.paths['/api/videos/mine'].get.security[0]", hasKey("session")))
                .andExpect(jsonPath("$.paths['/api/videos'].get.security").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/videos/{id}'].get.responses", hasKey("404")))
                // Only the documented responses, not every exception handler on every endpoint.
                .andExpect(jsonPath("$.paths['/api/videos/{id}'].get.responses", not(hasKey("413"))));
    }

    @Test
    void swaggerUiIsServedWithoutSession() throws Exception {
        mockMvc.perform(get("/swagger-ui.html"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/swagger-ui/index.html*"));
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Swagger UI")));
    }
}
