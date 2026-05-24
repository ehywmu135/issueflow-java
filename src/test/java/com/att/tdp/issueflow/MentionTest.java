package com.att.tdp.issueflow;

import com.att.tdp.issueflow.entity.Project;
import com.att.tdp.issueflow.entity.Ticket;
import com.att.tdp.issueflow.entity.User;
import com.att.tdp.issueflow.enums.TicketPriority;
import com.att.tdp.issueflow.enums.TicketStatus;
import com.att.tdp.issueflow.enums.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class MentionTest extends BaseIntegrationTest {

    @Test
    void createCommentWithMentionStoresMention() throws Exception {
        User admin = createUser("admin1", UserRole.ADMIN);
        User dev = createUser("dev1", UserRole.DEVELOPER);
        Project project = createProject("proj1", admin);
        Ticket ticket = createTicket(project, TicketStatus.TODO, TicketPriority.LOW);

        String body = """
                {"authorId":%d,"content":"Hello @dev1 please review"}
                """.formatted(admin.getId());

        mockMvc.perform(post("/tickets/" + ticket.getId() + "/comments")
                        .header("Authorization", bearer(admin.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mentionedUsers[0].username").value("dev1"));
    }

    @Test
    void mentionIsCaseInsensitive() throws Exception {
        User admin = createUser("admin2", UserRole.ADMIN);
        User dev = createUser("DevUser2", UserRole.DEVELOPER);
        Project project = createProject("proj2", admin);
        Ticket ticket = createTicket(project, TicketStatus.TODO, TicketPriority.LOW);

        String body = """
                {"authorId":%d,"content":"Hey @devuser2 check this"}
                """.formatted(admin.getId());

        mockMvc.perform(post("/tickets/" + ticket.getId() + "/comments")
                        .header("Authorization", bearer(admin.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mentionedUsers[0].username").value("DevUser2"));
    }

    @Test
    void getMentionsForUserReturnsPaginatedComments() throws Exception {
        User admin = createUser("admin3", UserRole.ADMIN);
        User dev = createUser("dev3", UserRole.DEVELOPER);
        Project project = createProject("proj3", admin);
        Ticket ticket = createTicket(project, TicketStatus.TODO, TicketPriority.LOW);

        String body = """
                {"authorId":%d,"content":"Hey @dev3 please look at this"}
                """.formatted(admin.getId());

        mockMvc.perform(post("/tickets/" + ticket.getId() + "/comments")
                        .header("Authorization", bearer(admin.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk());

        mockMvc.perform(get("/users/" + dev.getId() + "/mentions?page=1&pageSize=10")
                        .header("Authorization", bearer(dev.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.data[0].content").value("Hey @dev3 please look at this"));
    }

    @Test
    void updateCommentReplacesMentions() throws Exception {
        User admin = createUser("admin4", UserRole.ADMIN);
        User dev1 = createUser("dev4a", UserRole.DEVELOPER);
        User dev2 = createUser("dev4b", UserRole.DEVELOPER);
        Project project = createProject("proj4", admin);
        Ticket ticket = createTicket(project, TicketStatus.TODO, TicketPriority.LOW);

        // Create comment mentioning dev4a
        String createBody = """
                {"authorId":%d,"content":"Hello @dev4a"}
                """.formatted(admin.getId());

        String commentId = mockMvc.perform(post("/tickets/" + ticket.getId() + "/comments")
                        .header("Authorization", bearer(admin.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        Long id = new com.fasterxml.jackson.databind.ObjectMapper()
                .readTree(commentId).get("id").asLong();

        // Update to mention dev4b instead
        String updateBody = "{\"content\":\"Hello @dev4b\"}";

        mockMvc.perform(patch("/tickets/" + ticket.getId() + "/comments/" + id)
                        .header("Authorization", bearer(admin.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mentionedUsers[0].username").value("dev4b"))
                .andExpect(jsonPath("$.mentionedUsers.length()").value(1));
    }
}
