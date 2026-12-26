package com.att.tdp.issueflow;

import com.att.tdp.issueflow.demo.DemoDataService;
import com.att.tdp.issueflow.repository.TicketRepository;
import com.att.tdp.issueflow.repository.UserRepository;
import com.att.tdp.issueflow.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Verifies the public demo: open UI, protected API, sample data, blocked actions, reset. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("demo")
class DemoProfileTest {

    @Autowired MockMvc mockMvc;
    @Autowired DemoDataService demoDataService;
    @Autowired TicketRepository ticketRepository;
    @Autowired UserRepository userRepository;
    @Autowired JwtUtil jwtUtil;

    @BeforeEach
    void reset() {
        demoDataService.reset();
    }

    private String admin() {
        return "Bearer " + jwtUtil.generateToken(1L);
    }

    @Test
    void uiIsPublicButApiIsNot() throws Exception {
        for (String path : new String[]{"/index.html", "/app.js", "/styles.css"}) {
            mockMvc.perform(get(path)).andExpect(status().isOk());
        }
        mockMvc.perform(get("/")).andExpect(status().isOk());
        mockMvc.perform(get("/projects")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/users")).andExpect(status().isUnauthorized());
    }

    @Test
    void demoAccountsCanLogIn() throws Exception {
        for (String name : new String[]{"admin", "dana"}) {
            mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"username\":\"" + name + "\",\"password\":\"demo1234\"}"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.accessToken").exists());
        }
    }

    @Test
    void userChangesAndUploadsAreBlocked() throws Exception {
        mockMvc.perform(delete("/users/2").header("Authorization", admin())).andExpect(status().isForbidden());
        mockMvc.perform(post("/users/update/1").header("Authorization", admin())
                .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"DEVELOPER\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(multipart("/tickets/1/attachments")
                .file(new MockMultipartFile("file", "a.txt", "text/plain", "x".getBytes()))
                .header("Authorization", admin())).andExpect(status().isForbidden());
        assertEquals(3, userRepository.count());
    }

    @Test
    void resetRestoresSampleDataWithSameIds() throws Exception {
        mockMvc.perform(delete("/tickets/1").header("Authorization", admin())).andExpect(status().isOk());
        mockMvc.perform(get("/tickets/1").header("Authorization", admin())).andExpect(status().isNotFound());
        demoDataService.reset();
        assertEquals(7, ticketRepository.count());
        mockMvc.perform(get("/tickets/1").header("Authorization", admin())).andExpect(status().isOk());
    }
}
