package com.hireflow.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Starts the whole app (with the in-memory H2 database) and checks login + role-based access. */
@SpringBootTest(properties = {"app.upload-dir=target/test-uploads", "app.seed-demo-data=true"})
@AutoConfigureMockMvc
class AuthAndAccessIntegrationTest {

    private static final String JOB_JSON_TEMPLATE =
            "{\"title\":\"Test Job\",\"description\":\"Test description\",\"location\":\"Chennai\",\"requiredSkills\":[\"java\",\"sql\"]}";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String login(String email, String password) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of("email", email, "password", password));
        String response = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("token").asText();
    }

    @Test
    void anyoneCanBrowseOpenJobs() throws Exception {
        mvc.perform(get("/api/jobs")).andExpect(status().isOk());
    }

    @Test
    void protectedEndpointWithoutTokenIsUnauthorized() throws Exception {
        mvc.perform(get("/api/applications/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void wrongPasswordIsRejected() throws Exception {
        String body = objectMapper.writeValueAsString(
                Map.of("email", "candidate@hireflow.dev", "password", "wrong-password"));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void candidateCannotCreateJob() throws Exception {
        String token = login("candidate@hireflow.dev", "Candidate@123");
        mvc.perform(post("/api/jobs")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JOB_JSON_TEMPLATE))
                .andExpect(status().isForbidden());
    }

    @Test
    void hrCanCreateJob() throws Exception {
        String token = login("hr@hireflow.dev", "Hr@12345");
        mvc.perform(post("/api/jobs")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JOB_JSON_TEMPLATE))
                .andExpect(status().isCreated());
    }

    @Test
    void registerThenLoginWorksAndDuplicateEmailIsRejected() throws Exception {
        String email = "new-" + UUID.randomUUID() + "@example.com";
        String body = objectMapper.writeValueAsString(
                Map.of("name", "New User", "email", email, "password", "secret123"));

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());

        // the new user can log in and is a CANDIDATE (cannot post jobs)
        String token = login(email, "secret123");
        mvc.perform(post("/api/jobs")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JOB_JSON_TEMPLATE))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidRegistrationIsBadRequest() throws Exception {
        String body = objectMapper.writeValueAsString(
                Map.of("name", "", "email", "not-an-email", "password", "123"));
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }
}
