package com.tecnocampus.LS2.protube_back.infrastructure.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tecnocampus.LS2.protube_back.application.port.out.VideoRepository;
import com.tecnocampus.LS2.protube_back.domain.model.Video;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** US-11 over HTTP, with the real security filter chain and database. */
@SpringBootTest({
        "pro_tube.store.dir=c:",
        "pro_tube.load_initial_data=false"
})
@AutoConfigureMockMvc
@Transactional
class AnalyticsApiTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @Autowired
    VideoRepository videoRepository;

    private record Account(MockHttpSession session, Long id) {
    }

    private Account register(String username) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + username + "@mail.com\",\"username\":\"" + username
                                + "\",\"password\":\"password123\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        return new Account((MockHttpSession) result.getRequest().getSession(false), idOf(result));
    }

    private Long idOf(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private Long upload(Account owner, String title, long secondsAfterEpoch) {
        return videoRepository.save(new Video(null, "upload-" + title, title, "owner", "", 0, 0, 0, 0, 0,
                Instant.ofEpochSecond(secondsAfterEpoch), owner.id(), List.of(), null)).id();
    }

    @Test
    void visitorsCantSeeAnalytics() throws Exception {
        mockMvc.perform(get("/api/analytics")).andExpect(status().isUnauthorized());
    }

    @Test
    void aUserWithoutUploadsGetsZeroTotalsAndNoVideos() throws Exception {
        Account carla = register("carla");

        mockMvc.perform(get("/api/analytics").session(carla.session()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totals.videos").value(0))
                .andExpect(jsonPath("$.totals.views").value(0))
                .andExpect(jsonPath("$.totals.likes").value(0))
                .andExpect(jsonPath("$.totals.comments").value(0))
                .andExpect(jsonPath("$.totals.commentLikes").value(0))
                .andExpect(jsonPath("$.videos").isEmpty());
    }

    @Test
    void anyoneCanAddAViewButOnlyToAnExistingVideo() throws Exception {
        Account carla = register("carla");
        Long videoId = upload(carla, "Clip", 0);

        mockMvc.perform(post("/api/videos/{id}/views", videoId)).andExpect(status().isNoContent());
        mockMvc.perform(post("/api/videos/{id}/views", -1)).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/videos/{id}", videoId)).andExpect(jsonPath("$.viewCount").value(1));
    }

    @Test
    void theOwnerSeesTheMetricsOfTheirOwnVideosOnly() throws Exception {
        Account carla = register("carla");
        Account dani = register("dani");
        Long quiet = upload(carla, "Quiet", 1);
        Long popular = upload(carla, "Popular", 2);
        upload(dani, "Dani's", 3);

        mockMvc.perform(post("/api/videos/{id}/views", popular));
        mockMvc.perform(post("/api/videos/{id}/views", popular).session(dani.session()));
        mockMvc.perform(post("/api/videos/{id}/views", quiet));
        MvcResult comment = mockMvc.perform(post("/api/videos/{id}/comments", popular).session(dani.session())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"Great\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        Long commentId = idOf(comment);
        mockMvc.perform(post("/api/comments/{id}/replies", commentId).session(carla.session())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"Thanks\"}"))
                .andExpect(status().isCreated());
        mockMvc.perform(put("/api/comments/{id}/like", commentId).session(carla.session()))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/videos/{id}/like", popular).session(dani.session()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/analytics").session(carla.session()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totals.videos").value(2))
                .andExpect(jsonPath("$.totals.views").value(3))
                .andExpect(jsonPath("$.totals.likes").value(1))
                .andExpect(jsonPath("$.totals.comments").value(2))
                .andExpect(jsonPath("$.totals.commentLikes").value(1))
                .andExpect(jsonPath("$.videos.length()").value(2))
                .andExpect(jsonPath("$.videos[0].id").value(popular))
                .andExpect(jsonPath("$.videos[0].fileKey").value("upload-Popular"))
                .andExpect(jsonPath("$.videos[0].title").value("Popular"))
                .andExpect(jsonPath("$.videos[0].publishedAt").value("1970-01-01T00:00:02Z"))
                .andExpect(jsonPath("$.videos[0].views").value(2))
                .andExpect(jsonPath("$.videos[0].likes").value(1))
                .andExpect(jsonPath("$.videos[0].comments").value(2))
                .andExpect(jsonPath("$.videos[0].commentLikes").value(1))
                .andExpect(jsonPath("$.videos[1].id").value(quiet))
                .andExpect(jsonPath("$.videos[1].views").value(1))
                .andExpect(jsonPath("$.videos[1].likes").value(0))
                .andExpect(jsonPath("$.videos[1].comments").value(0));
    }
}
