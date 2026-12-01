package com.tecnocampus.LS2.protube_back.infrastructure.web;

import com.fasterxml.jackson.databind.ObjectMapper;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static com.tecnocampus.LS2.protube_back.domain.model.VideoFixtures.video;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** US-09 and US-10 over HTTP, with the real security filter chain and database. */
@SpringBootTest({
        "pro_tube.store.dir=c:",
        "pro_tube.load_initial_data=false"
})
@AutoConfigureMockMvc
@Transactional
class CommentsApiTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @Autowired
    VideoRepository videoRepository;

    Long videoId;

    @BeforeEach
    void saveVideo() {
        videoId = videoRepository.save(video(null, "comments-api-test")).id();
    }

    private MockHttpSession register() throws Exception {
        return register("carla");
    }

    private MockHttpSession register(String username) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + username + "@mail.com\",\"username\":\"" + username
                                + "\",\"password\":\"password123\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    private MockHttpServletRequestBuilder comment(Long id, String text) throws Exception {
        return post("/api/videos/{id}/comments", id).contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("text", text)));
    }

    private MockHttpServletRequestBuilder reply(Long commentId, String text) throws Exception {
        return post("/api/comments/{id}/replies", commentId).contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("text", text)));
    }

    private Long idOf(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private Long addComment(MockHttpSession session, String text) throws Exception {
        return idOf(mockMvc.perform(comment(videoId, text).session(session)).andReturn());
    }

    @Test
    void aSignedInUserCommentsAndEveryoneSeesItNewestFirst() throws Exception {
        MockHttpSession carla = register();

        mockMvc.perform(comment(videoId, "  First  ").session(carla))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.authorId").isNumber())
                .andExpect(jsonPath("$.authorName").value("carla"))
                .andExpect(jsonPath("$.text").value("First"))
                .andExpect(jsonPath("$.createdAt").isString());
        mockMvc.perform(comment(videoId, "Second").session(carla)).andExpect(status().isCreated());

        // No session: reading is public.
        mockMvc.perform(get("/api/videos/{id}/comments", videoId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].text").value("Second"))
                .andExpect(jsonPath("$[1].text").value("First"));
    }

    @Test
    void visitorsCannotComment() throws Exception {
        mockMvc.perform(comment(videoId, "Hi")).andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/videos/{id}/comments", videoId)).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void emptyOrTooLongCommentsAreRejected() throws Exception {
        MockHttpSession carla = register();

        mockMvc.perform(comment(videoId, "   ").session(carla))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Comment must have between 1 and 1000 characters"));
        mockMvc.perform(comment(videoId, "a".repeat(1001)).session(carla)).andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/videos/{id}/comments", videoId).contentType(MediaType.APPLICATION_JSON)
                .content("{}").session(carla)).andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/videos/{id}/comments", videoId)).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void commentsOfAnUnknownVideoAreNotFound() throws Exception {
        mockMvc.perform(get("/api/videos/{id}/comments", 999_999)).andExpect(status().isNotFound());
        mockMvc.perform(comment(999_999L, "Hi").session(register())).andExpect(status().isNotFound());
    }

    // US-10

    @Test
    void aNewCommentHasNoLikesAndNoReplies() throws Exception {
        mockMvc.perform(comment(videoId, "Hi").session(register()))
                .andExpect(jsonPath("$.parentId").isEmpty())
                .andExpect(jsonPath("$.likeCount").value(0))
                .andExpect(jsonPath("$.likedByMe").value(false))
                .andExpect(jsonPath("$.replies.length()").value(0));
    }

    @Test
    void repliesAreShownNestedUnderTheirCommentOldestFirst() throws Exception {
        MockHttpSession carla = register("carla");
        MockHttpSession dani = register("dani");
        Long question = addComment(carla, "Question?");
        addComment(carla, "Another comment");

        mockMvc.perform(reply(question, " Answer ").session(dani))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.parentId").value(question))
                .andExpect(jsonPath("$.authorName").value("dani"))
                .andExpect(jsonPath("$.text").value("Answer"));
        Long answer = idOf(mockMvc.perform(reply(question, "Thanks").session(carla)).andReturn());
        // Replying to a reply adds it to the same top-level comment.
        mockMvc.perform(reply(answer, "@carla you're welcome").session(dani))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.parentId").value(question));

        mockMvc.perform(get("/api/videos/{id}/comments", videoId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].text").value("Another comment"))
                .andExpect(jsonPath("$[0].replies.length()").value(0))
                .andExpect(jsonPath("$[1].text").value("Question?"))
                .andExpect(jsonPath("$[1].replies.length()").value(3))
                .andExpect(jsonPath("$[1].replies[0].text").value("Answer"))
                .andExpect(jsonPath("$[1].replies[1].text").value("Thanks"))
                .andExpect(jsonPath("$[1].replies[2].text").value("@carla you're welcome"))
                .andExpect(jsonPath("$[1].replies[2].replies.length()").value(0));
    }

    @Test
    void likesCountOncePerUserAndShowEachViewersState() throws Exception {
        MockHttpSession carla = register("carla");
        MockHttpSession dani = register("dani");
        Long commentId = addComment(carla, "Like me");

        mockMvc.perform(put("/api/comments/{id}/like", commentId).session(carla))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.likeCount").value(1))
                .andExpect(jsonPath("$.liked").value(true));
        mockMvc.perform(put("/api/comments/{id}/like", commentId).session(carla))
                .andExpect(jsonPath("$.likeCount").value(1));
        mockMvc.perform(put("/api/comments/{id}/like", commentId).session(dani))
                .andExpect(jsonPath("$.likeCount").value(2));

        mockMvc.perform(get("/api/videos/{id}/comments", videoId).session(carla))
                .andExpect(jsonPath("$[0].likeCount").value(2))
                .andExpect(jsonPath("$[0].likedByMe").value(true));
        mockMvc.perform(get("/api/videos/{id}/comments", videoId))
                .andExpect(jsonPath("$[0].likeCount").value(2))
                .andExpect(jsonPath("$[0].likedByMe").value(false));

        mockMvc.perform(delete("/api/comments/{id}/like", commentId).session(carla))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.likeCount").value(1))
                .andExpect(jsonPath("$.liked").value(false));
        mockMvc.perform(delete("/api/comments/{id}/like", commentId).session(carla))
                .andExpect(jsonPath("$.likeCount").value(1));
        mockMvc.perform(get("/api/videos/{id}/comments", videoId).session(carla))
                .andExpect(jsonPath("$[0].likeCount").value(1))
                .andExpect(jsonPath("$[0].likedByMe").value(false));
    }

    @Test
    void repliesCanBeLikedToo() throws Exception {
        MockHttpSession carla = register("carla");
        Long commentId = addComment(carla, "Question?");
        Long replyId = idOf(mockMvc.perform(reply(commentId, "Answer").session(carla)).andReturn());

        mockMvc.perform(put("/api/comments/{id}/like", replyId).session(carla))
                .andExpect(jsonPath("$.likeCount").value(1));

        mockMvc.perform(get("/api/videos/{id}/comments", videoId).session(carla))
                .andExpect(jsonPath("$[0].likeCount").value(0))
                .andExpect(jsonPath("$[0].replies[0].likeCount").value(1))
                .andExpect(jsonPath("$[0].replies[0].likedByMe").value(true));
    }

    @Test
    void visitorsCannotReplyOrLike() throws Exception {
        Long commentId = addComment(register(), "Hi");

        mockMvc.perform(reply(commentId, "Hello")).andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/comments/{id}/like", commentId)).andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/comments/{id}/like", commentId)).andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/videos/{id}/comments", videoId))
                .andExpect(jsonPath("$[0].likeCount").value(0))
                .andExpect(jsonPath("$[0].replies.length()").value(0));
    }

    @Test
    void invalidRepliesAndUnknownCommentsAreRejected() throws Exception {
        MockHttpSession carla = register();
        Long commentId = addComment(carla, "Hi");

        mockMvc.perform(reply(commentId, "  ").session(carla))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Comment must have between 1 and 1000 characters"));
        mockMvc.perform(reply(999_999L, "Hello").session(carla))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Comment 999999 not found"));
        mockMvc.perform(put("/api/comments/{id}/like", 999_999).session(carla)).andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/comments/{id}/like", 999_999).session(carla)).andExpect(status().isNotFound());

        mockMvc.perform(get("/api/videos/{id}/comments", videoId)).andExpect(jsonPath("$[0].replies.length()").value(0));
    }
}
