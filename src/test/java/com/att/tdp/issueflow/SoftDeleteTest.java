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

class SoftDeleteTest extends BaseIntegrationTest {

    @Test
    void softDeletedTicketNotReturnedInList() throws Exception {
        User admin = createUser("admin1", UserRole.ADMIN);
        Project project = createProject("proj1", admin);
        Ticket ticket = createTicket(project, TicketStatus.TODO, TicketPriority.LOW);
        String auth = bearer(admin.getId());

        mockMvc.perform(delete("/tickets/" + ticket.getId())
                        .header("Authorization", auth))
                .andExpect(status().isOk());

        mockMvc.perform(get("/tickets?projectId=" + project.getId())
                        .header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[?(@.id == " + ticket.getId() + ")]").doesNotExist());
    }

    @Test
    void softDeletedTicketReturns404OnGet() throws Exception {
        User admin = createUser("admin2", UserRole.ADMIN);
        Project project = createProject("proj2", admin);
        Ticket ticket = createTicket(project, TicketStatus.TODO, TicketPriority.LOW);
        String auth = bearer(admin.getId());

        mockMvc.perform(delete("/tickets/" + ticket.getId())
                        .header("Authorization", auth))
                .andExpect(status().isOk());

        mockMvc.perform(get("/tickets/" + ticket.getId())
                        .header("Authorization", auth))
                .andExpect(status().isNotFound());
    }

    @Test
    void commentOnSoftDeletedTicketReturns404() throws Exception {
        User admin = createUser("admin3", UserRole.ADMIN);
        Project project = createProject("proj3", admin);
        Ticket ticket = createTicket(project, TicketStatus.TODO, TicketPriority.LOW);
        String auth = bearer(admin.getId());

        mockMvc.perform(delete("/tickets/" + ticket.getId())
                        .header("Authorization", auth))
                .andExpect(status().isOk());

        mockMvc.perform(post("/tickets/" + ticket.getId() + "/comments")
                        .header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"authorId\":" + admin.getId() + ",\"content\":\"hello\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void adminCanRestoreTicket() throws Exception {
        User admin = createUser("admin4", UserRole.ADMIN);
        Project project = createProject("proj4", admin);
        Ticket ticket = createTicket(project, TicketStatus.TODO, TicketPriority.LOW);
        String auth = bearer(admin.getId());

        mockMvc.perform(delete("/tickets/" + ticket.getId())
                        .header("Authorization", auth))
                .andExpect(status().isOk());

        mockMvc.perform(post("/tickets/" + ticket.getId() + "/restore")
                        .header("Authorization", auth))
                .andExpect(status().isOk());

        mockMvc.perform(get("/tickets/" + ticket.getId())
                        .header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ticket.getId()));
    }

    @Test
    void softDeletedProjectNotReturnedInList() throws Exception {
        User admin = createUser("admin5", UserRole.ADMIN);
        Project project = createProject("proj5", admin);
        String auth = bearer(admin.getId());

        mockMvc.perform(delete("/projects/" + project.getId())
                        .header("Authorization", auth))
                .andExpect(status().isOk());

        mockMvc.perform(get("/projects")
                        .header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + project.getId() + ")]").doesNotExist());
    }

    @Test
    void nonAdminCannotRestoreTicket() throws Exception {
        User admin = createUser("admin6", UserRole.ADMIN);
        User dev = createUser("dev6", UserRole.DEVELOPER);
        Project project = createProject("proj6", admin);
        Ticket ticket = createTicket(project, TicketStatus.TODO, TicketPriority.LOW);
        String adminAuth = bearer(admin.getId());

        mockMvc.perform(delete("/tickets/" + ticket.getId())
                        .header("Authorization", adminAuth))
                .andExpect(status().isOk());

        mockMvc.perform(post("/tickets/" + ticket.getId() + "/restore")
                        .header("Authorization", bearer(dev.getId())))
                .andExpect(status().isForbidden());
    }
}
