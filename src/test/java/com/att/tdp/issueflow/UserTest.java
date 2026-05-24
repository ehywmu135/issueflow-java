package com.att.tdp.issueflow;

import com.att.tdp.issueflow.entity.User;
import com.att.tdp.issueflow.enums.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class UserTest extends BaseIntegrationTest {

    @Test
    void createUserReturnsCorrectFields() throws Exception {
        User actor = createUser("actor", UserRole.ADMIN);

        mockMvc.perform(post("/users")
                        .header("Authorization", bearer(actor.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"newuser","email":"new@test.com",
                                 "fullName":"New User","role":"DEVELOPER","password":"pass"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("newuser"))
                .andExpect(jsonPath("$.email").value("new@test.com"))
                .andExpect(jsonPath("$.role").value("DEVELOPER"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void createUserWithDuplicateUsernameReturns409() throws Exception {
        User actor = createUser("actor2", UserRole.ADMIN);
        createUser("taken", UserRole.DEVELOPER);

        mockMvc.perform(post("/users")
                        .header("Authorization", bearer(actor.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"taken","email":"unique@test.com",
                                 "fullName":"X","role":"DEVELOPER","password":"pass"}
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void createUserWithDuplicateEmailReturns409() throws Exception {
        User actor = createUser("actor3", UserRole.ADMIN);
        createUser("existing3", UserRole.DEVELOPER);

        mockMvc.perform(post("/users")
                        .header("Authorization", bearer(actor.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"different","email":"existing3@test.com",
                                 "fullName":"X","role":"DEVELOPER","password":"pass"}
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void createUserMissingRequiredFieldReturns400() throws Exception {
        User actor = createUser("actor4", UserRole.ADMIN);

        mockMvc.perform(post("/users")
                        .header("Authorization", bearer(actor.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"x@test.com\",\"fullName\":\"X\",\"role\":\"DEVELOPER\",\"password\":\"p\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getUserByIdReturnsUser() throws Exception {
        User actor = createUser("actor5", UserRole.ADMIN);
        User target = createUser("target5", UserRole.DEVELOPER);

        mockMvc.perform(get("/users/" + target.getId())
                        .header("Authorization", bearer(actor.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(target.getId()))
                .andExpect(jsonPath("$.username").value("target5"));
    }

    @Test
    void getUserByIdNotFoundReturns404() throws Exception {
        User actor = createUser("actor6", UserRole.ADMIN);

        mockMvc.perform(get("/users/999999")
                        .header("Authorization", bearer(actor.getId())))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateUserFullNameSucceeds() throws Exception {
        User actor = createUser("actor7", UserRole.ADMIN);
        User target = createUser("target7", UserRole.DEVELOPER);

        mockMvc.perform(post("/users/update/" + target.getId())
                        .header("Authorization", bearer(actor.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Updated Name\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/users/" + target.getId())
                        .header("Authorization", bearer(actor.getId())))
                .andExpect(jsonPath("$.fullName").value("Updated Name"));
    }

    @Test
    void getAllUsersReturnsList() throws Exception {
        User actor = createUser("actor8", UserRole.ADMIN);
        createUser("user8a", UserRole.DEVELOPER);
        createUser("user8b", UserRole.DEVELOPER);

        mockMvc.perform(get("/users")
                        .header("Authorization", bearer(actor.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
    }
}
