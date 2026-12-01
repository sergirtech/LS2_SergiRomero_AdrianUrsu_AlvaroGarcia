package com.tecnocampus.LS2.protube_back.infrastructure.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tecnocampus.LS2.protube_back.domain.model.AvatarFixtures;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** US-03 over HTTP, with the real security filter chain and database. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProfileApiTest {

    private static final byte[] MP4 = "\0\0\0\u0018ftypisom-rest".getBytes(StandardCharsets.ISO_8859_1);

    @TempDir
    static Path storeDir;

    @DynamicPropertySource
    static void store(DynamicPropertyRegistry registry) {
        registry.add("pro_tube.store.dir", storeDir::toString);
        registry.add("pro_tube.load_initial_data", () -> "false");
    }

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    private record SignedIn(MockHttpSession session, long id) {
    }

    private SignedIn register(String name) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + name + "@mail.com\",\"username\":\"" + name
                                + "\",\"password\":\"password123\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode user = objectMapper.readTree(result.getResponse().getContentAsString());
        return new SignedIn((MockHttpSession) result.getRequest().getSession(false), user.get("id").asLong());
    }

    private static MockMultipartFile image(byte[] content) {
        return new MockMultipartFile("file", "me.png", "image/png", content);
    }

    @Test
    void anyoneCanReadAPublicProfileWithoutTheEmail() throws Exception {
        SignedIn ana = register("ana");

        mockMvc.perform(get("/api/users/{id}", ana.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ana.id()))
                .andExpect(jsonPath("$.username").value("ana"))
                .andExpect(jsonPath("$.description").value(nullValue()))
                .andExpect(jsonPath("$.avatarVersion").value(nullValue()))
                .andExpect(jsonPath("$.videoCount").value(0))
                .andExpect(jsonPath("$.email").doesNotExist());
    }

    @Test
    void unknownProfileIs404() throws Exception {
        mockMvc.perform(get("/api/users/{id}", 999_999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("User 999999 not found"));
        mockMvc.perform(get("/api/users/{id}/videos", 999_999)).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/users/{id}/avatar", 999_999)).andExpect(status().isNotFound());
    }

    @Test
    void editingNeedsASession() throws Exception {
        mockMvc.perform(put("/api/users/me").contentType(MediaType.APPLICATION_JSON).content("{\"description\":\"x\"}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(multipart(HttpMethod.PUT, "/api/users/me/avatar").file(image(AvatarFixtures.PNG)))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/users/me/avatar")).andExpect(status().isUnauthorized());
    }

    @Test
    void theOwnerEditsTheDescriptionAndEveryoneSeesIt() throws Exception {
        SignedIn ana = register("ana");

        mockMvc.perform(put("/api/users/me").session(ana.session()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"  I film the sea  \"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("I film the sea"));

        mockMvc.perform(get("/api/users/{id}", ana.id()))
                .andExpect(jsonPath("$.description").value("I film the sea"));
    }

    @Test
    void tooLongDescriptionIs400() throws Exception {
        SignedIn ana = register("ana");

        mockMvc.perform(put("/api/users/me").session(ana.session()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"" + "a".repeat(501) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("The description must be 500 characters or fewer"));
    }

    @Test
    void theOwnerUploadsReplacesAndDeletesTheAvatar() throws Exception {
        SignedIn ana = register("ana");

        mockMvc.perform(multipart(HttpMethod.PUT, "/api/users/me/avatar").file(image(AvatarFixtures.PNG))
                        .session(ana.session()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.avatarVersion").isNumber());

        mockMvc.perform(get("/api/users/{id}/avatar", ana.id()))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andExpect(content().bytes(AvatarFixtures.PNG))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));

        // The browser's Content-Type is ignored: the bytes decide.
        mockMvc.perform(multipart(HttpMethod.PUT, "/api/users/me/avatar").file(image(AvatarFixtures.JPEG))
                        .session(ana.session()))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/users/{id}/avatar", ana.id()))
                .andExpect(content().contentType("image/jpeg"));

        mockMvc.perform(delete("/api/users/me/avatar").session(ana.session()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.avatarVersion").value(nullValue()));
        mockMvc.perform(get("/api/users/{id}/avatar", ana.id())).andExpect(status().isNotFound());
    }

    @Test
    void invalidOrMissingAvatarIs400() throws Exception {
        SignedIn ana = register("ana");
        byte[] script = "<svg><script>alert(1)</script></svg>".getBytes(StandardCharsets.UTF_8);

        mockMvc.perform(multipart(HttpMethod.PUT, "/api/users/me/avatar").file(image(script)).session(ana.session()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("The avatar must be a PNG, JPEG or WebP image"));
        mockMvc.perform(multipart(HttpMethod.PUT, "/api/users/me/avatar").session(ana.session()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Choose an image for your avatar"));
    }

    @Test
    void theProfileListsTheUsersUploadedVideos() throws Exception {
        SignedIn ana = register("ana");
        SignedIn bob = register("bob");
        mockMvc.perform(multipart("/api/videos").file(new MockMultipartFile("file", "a.mp4", "video/mp4", MP4))
                        .param("title", "Ana's trip").session(ana.session()))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/users/{id}", ana.id())).andExpect(jsonPath("$.videoCount").value(1));
        mockMvc.perform(get("/api/users/{id}/videos", ana.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].title").value("Ana's trip"));
        mockMvc.perform(get("/api/users/{id}/videos", bob.id()))
                .andExpect(jsonPath("$.totalItems").value(0));
    }
}
