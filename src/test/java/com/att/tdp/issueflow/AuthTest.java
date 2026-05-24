package com.att.tdp.issueflow;

import com.att.tdp.issueflow.entity.User;
import com.att.tdp.issueflow.enums.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AuthTest extends BaseIntegrationTest {

    @Test
    void loginWithValidCredentialsReturnsToken() throws Exception {
        createUser("alice", UserRole.ADMIN);

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"alice\",\"password\":\"password\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.expiresIn").isNumber());
    }

    @Test
    void loginWithWrongPasswordReturns400() throws Exception {
        createUser("bob", UserRole.ADMIN);

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"bob\",\"password\":\"wrongpass\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void loginWithUnknownUserReturns400() throws Exception {
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"nobody\",\"password\":\"password\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void protectedEndpointWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/projects"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpointWithValidTokenSucceeds() throws Exception {
        User admin = createUser("carol", UserRole.ADMIN);

        mockMvc.perform(get("/projects")
                        .header("Authorization", bearer(admin.getId())))
                .andExpect(status().isOk());
    }

    @Test
    void logoutInvalidatesToken() throws Exception {
        User admin = createUser("dave", UserRole.ADMIN);
        String token = token(admin.getId());

        mockMvc.perform(post("/auth/logout")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/projects")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getMeReturnsCurrentUser() throws Exception {
        User admin = createUser("eve", UserRole.ADMIN);

        mockMvc.perform(get("/auth/me")
                        .header("Authorization", bearer(admin.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("eve"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }
}
