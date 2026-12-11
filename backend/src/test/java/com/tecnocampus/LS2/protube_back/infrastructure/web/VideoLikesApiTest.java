package com.tecnocampus.LS2.protube_back.infrastructure.web;

import com.tecnocampus.LS2.protube_back.application.port.out.VideoRepository;
import org.junit.jupiter.api.BeforeEach;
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

/** Video likes (D29) over HTTP, with the real security filter chain and database. */
@SpringBootTest({
        "pro_tube.store.dir=c:",
        "pro_tube.load_initial_data=false"
})
@AutoConfigureMockMvc
@Transactional
class VideoLikesApiTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    VideoRepository videoRepository;

    Long videoId;

    @BeforeEach
    void saveVideo() {
        // Imported video with 1 like from the videoGrabber (VideoFixtures).
        videoId = videoRepository.save(video(null, "video-likes-api-test")).id();
    }

    private MockHttpSession register(String username) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + username + "@mail.com\",\"username\":\"" + username
                                + "\",\"password\":\"password123\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    @Test
    void visitorsSeeTheLikesButCannotLike() throws Exception {
        mockMvc.perform(get("/api/videos/{id}/like", videoId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.likeCount").value(1))
                .andExpect(jsonPath("$.liked").value(false));
        mockMvc.perform(put("/api/videos/{id}/like", videoId)).andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/videos/{id}/like", videoId)).andExpect(status().isUnauthorized());
    }

    @Test
    void likesCountOncePerUserAndShowEachViewersState() throws Exception {
        MockHttpSession carla = register("carla");
        MockHttpSession dani = register("dani");

        mockMvc.perform(put("/api/videos/{id}/like", videoId).session(carla))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.likeCount").value(2))
                .andExpect(jsonPath("$.liked").value(true));
        mockMvc.perform(put("/api/videos/{id}/like", videoId).session(carla))
                .andExpect(jsonPath("$.likeCount").value(2));
        mockMvc.perform(put("/api/videos/{id}/like", videoId).session(dani))
                .andExpect(jsonPath("$.likeCount").value(3));

        mockMvc.perform(get("/api/videos/{id}/like", videoId).session(carla))
                .andExpect(jsonPath("$.likeCount").value(3))
                .andExpect(jsonPath("$.liked").value(true));

        mockMvc.perform(delete("/api/videos/{id}/like", videoId).session(carla))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.likeCount").value(2))
                .andExpect(jsonPath("$.liked").value(false));
        mockMvc.perform(delete("/api/videos/{id}/like", videoId).session(carla))
                .andExpect(jsonPath("$.likeCount").value(2));

        mockMvc.perform(get("/api/videos/{id}/like", videoId).session(carla))
                .andExpect(jsonPath("$.liked").value(false));
        mockMvc.perform(get("/api/videos/{id}/like", videoId).session(dani))
                .andExpect(jsonPath("$.liked").value(true));
    }

    @Test
    void unknownVideosAreNotFound() throws Exception {
        MockHttpSession carla = register("carla");

        mockMvc.perform(get("/api/videos/{id}/like", 999_999)).andExpect(status().isNotFound());
        mockMvc.perform(put("/api/videos/{id}/like", 999_999).session(carla)).andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/videos/{id}/like", 999_999).session(carla)).andExpect(status().isNotFound());
    }
}
