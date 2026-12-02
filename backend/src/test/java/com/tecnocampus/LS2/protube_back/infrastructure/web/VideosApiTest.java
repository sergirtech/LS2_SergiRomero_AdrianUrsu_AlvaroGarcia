package com.tecnocampus.LS2.protube_back.infrastructure.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** HTTP behaviour of the catalog endpoints, with the real security filter chain and exception handler. */
@SpringBootTest
@AutoConfigureMockMvc
class VideosApiTest {

    @Autowired
    MockMvc mockMvc;

    @Test
    void catalogIsPublicAndPaginated() throws Exception {
        mockMvc.perform(get("/api/videos").param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.items.length()").value(lessThanOrEqualTo(2)));
    }

    @Test
    void searchIsPublicAndNeverFails() throws Exception {
        // Odd input (wildcards, quotes, a very long query) is searched literally: no 4xx/5xx, maybe no results.
        for (String q : new String[]{"", "   ", "%_!'\"", "a".repeat(500), "zzz-nothing-matches-this"}) {
            mockMvc.perform(get("/api/videos").param("q", q).param("size", "3"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(lessThanOrEqualTo(3)));
        }
        mockMvc.perform(get("/api/videos").param("q", "zzz-nothing-matches-this"))
                .andExpect(jsonPath("$.totalItems").value(0))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    void unknownVideoIsNotFound() throws Exception {
        mockMvc.perform(get("/api/videos/{id}", 999_999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Video 999999 not found"));
    }
}
