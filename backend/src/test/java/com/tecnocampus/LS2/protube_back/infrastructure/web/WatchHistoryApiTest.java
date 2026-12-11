package com.tecnocampus.LS2.protube_back.infrastructure.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tecnocampus.LS2.protube_back.application.port.out.VideoRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static com.tecnocampus.LS2.protube_back.domain.model.VideoFixtures.video;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Watch history over HTTP, with the real security filter chain and database. */
@SpringBootTest({
        "pro_tube.store.dir=c:",
        "pro_tube.load_initial_data=false"
})
@AutoConfigureMockMvc
@Transactional
class WatchHistoryApiTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @Autowired
    VideoRepository videoRepository;

    private MockHttpSession register(String username) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + username + "@mail.com\",\"username\":\"" + username
                                + "\",\"password\":\"password123\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    private Long saveVideo(String fileKey) {
        return videoRepository.save(video(null, fileKey)).id();
    }

    private void watch(MockHttpSession session, Long videoId) throws Exception {
        mockMvc.perform(put("/api/history/{id}", videoId).session(session)).andExpect(status().isNoContent());
    }

    @Test
    void visitorsHaveNoHistory() throws Exception {
        Long videoId = saveVideo("a");

        mockMvc.perform(get("/api/history")).andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/history/{id}", videoId)).andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/history/{id}", videoId)).andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/history")).andExpect(status().isUnauthorized());
    }

    @Test
    void aNewUserHasAnEmptyHistory() throws Exception {
        MockHttpSession ana = register("ana");

        mockMvc.perform(get("/api/history").session(ana))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isEmpty())
                .andExpect(jsonPath("$.totalItems").value(0))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    void watchedVideosAreListedLastFirstWithoutRepeats() throws Exception {
        MockHttpSession ana = register("ana");
        Long first = saveVideo("a");
        Long second = saveVideo("b");

        watch(ana, first);
        watch(ana, second);
        watch(ana, first);

        mockMvc.perform(get("/api/history").session(ana))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.items[0].video.id").value(first))
                .andExpect(jsonPath("$.items[0].video.title").value("Title a"))
                .andExpect(jsonPath("$.items[0].video.fileKey").value("a"))
                .andExpect(jsonPath("$.items[0].watchedAt").isString())
                .andExpect(jsonPath("$.items[1].video.id").value(second));
    }

    @Test
    void watchingAnUnknownVideoIsNotFound() throws Exception {
        MockHttpSession ana = register("ana");

        mockMvc.perform(put("/api/history/{id}", 999_999).session(ana)).andExpect(status().isNotFound());
        mockMvc.perform(put("/api/history/{id}", "abc").session(ana)).andExpect(status().isBadRequest());
    }

    @Test
    void eachUserOnlySeesAndChangesTheirOwnHistory() throws Exception {
        MockHttpSession ana = register("ana");
        MockHttpSession bob = register("bob");
        Long first = saveVideo("a");
        Long second = saveVideo("b");
        watch(ana, first);
        watch(ana, second);
        watch(bob, first);

        mockMvc.perform(delete("/api/history/{id}", first).session(ana)).andExpect(status().isNoContent());

        mockMvc.perform(get("/api/history").session(ana))
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].video.id").value(second));
        mockMvc.perform(get("/api/history").session(bob))
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].video.id").value(first));
    }

    @Test
    void clearEmptiesTheHistory() throws Exception {
        MockHttpSession ana = register("ana");
        watch(ana, saveVideo("a"));
        watch(ana, saveVideo("b"));

        mockMvc.perform(delete("/api/history").session(ana)).andExpect(status().isNoContent());

        mockMvc.perform(get("/api/history").session(ana)).andExpect(jsonPath("$.totalItems").value(0));
    }

    @Test
    void theHistoryIsPaginated() throws Exception {
        MockHttpSession ana = register("ana");
        for (String key : new String[]{"a", "b", "c"}) {
            watch(ana, saveVideo(key));
        }

        mockMvc.perform(get("/api/history").param("page", "0").param("size", "2").session(ana))
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.hasNext").value(true));
        mockMvc.perform(get("/api/history").param("page", "1").param("size", "2").session(ana))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.hasNext").value(false));
    }
}
