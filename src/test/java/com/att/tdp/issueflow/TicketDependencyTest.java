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

class TicketDependencyTest extends BaseIntegrationTest {

    @Test
    void addDependencySucceedsAndAppearsInList() throws Exception {
        User admin = createUser("admin1", UserRole.ADMIN);
        Project project = createProject("proj1", admin);
        Ticket ticket = createTicket(project, TicketStatus.TODO, TicketPriority.LOW);
        Ticket blocker = createTicket(project, TicketStatus.TODO, TicketPriority.LOW);
        String auth = bearer(admin.getId());

        mockMvc.perform(post("/tickets/" + ticket.getId() + "/dependencies")
                        .header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"blockedBy\":" + blocker.getId() + "}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/tickets/" + ticket.getId() + "/dependencies")
                        .header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(blocker.getId()));
    }

    @Test
    void addSelfBlockerReturns400() throws Exception {
        User admin = createUser("admin2", UserRole.ADMIN);
        Project project = createProject("proj2", admin);
        Ticket ticket = createTicket(project, TicketStatus.TODO, TicketPriority.LOW);

        mockMvc.perform(post("/tickets/" + ticket.getId() + "/dependencies")
                        .header("Authorization", bearer(admin.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"blockedBy\":" + ticket.getId() + "}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void addCrossProjectDependencyReturns400() throws Exception {
        User admin = createUser("admin3", UserRole.ADMIN);
        Project project1 = createProject("proj3a", admin);
        Project project2 = createProject("proj3b", admin);
        Ticket ticket = createTicket(project1, TicketStatus.TODO, TicketPriority.LOW);
        Ticket blocker = createTicket(project2, TicketStatus.TODO, TicketPriority.LOW);

        mockMvc.perform(post("/tickets/" + ticket.getId() + "/dependencies")
                        .header("Authorization", bearer(admin.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"blockedBy\":" + blocker.getId() + "}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void addDuplicateDependencyReturns409() throws Exception {
        User admin = createUser("admin4", UserRole.ADMIN);
        Project project = createProject("proj4", admin);
        Ticket ticket = createTicket(project, TicketStatus.TODO, TicketPriority.LOW);
        Ticket blocker = createTicket(project, TicketStatus.TODO, TicketPriority.LOW);
        String auth = bearer(admin.getId());
        String body = "{\"blockedBy\":" + blocker.getId() + "}";

        mockMvc.perform(post("/tickets/" + ticket.getId() + "/dependencies")
                        .header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk());

        mockMvc.perform(post("/tickets/" + ticket.getId() + "/dependencies")
                        .header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void removeDependencySucceeds() throws Exception {
        User admin = createUser("admin5", UserRole.ADMIN);
        Project project = createProject("proj5", admin);
        Ticket ticket = createTicket(project, TicketStatus.TODO, TicketPriority.LOW);
        Ticket blocker = createTicket(project, TicketStatus.TODO, TicketPriority.LOW);
        String auth = bearer(admin.getId());

        mockMvc.perform(post("/tickets/" + ticket.getId() + "/dependencies")
                        .header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"blockedBy\":" + blocker.getId() + "}"))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/tickets/" + ticket.getId() + "/dependencies/" + blocker.getId())
                        .header("Authorization", auth))
                .andExpect(status().isOk());

        mockMvc.perform(get("/tickets/" + ticket.getId() + "/dependencies")
                        .header("Authorization", auth))
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void removeNonExistentDependencyReturns404() throws Exception {
        User admin = createUser("admin6", UserRole.ADMIN);
        Project project = createProject("proj6", admin);
        Ticket ticket = createTicket(project, TicketStatus.TODO, TicketPriority.LOW);
        Ticket blocker = createTicket(project, TicketStatus.TODO, TicketPriority.LOW);

        mockMvc.perform(delete("/tickets/" + ticket.getId() + "/dependencies/" + blocker.getId())
                        .header("Authorization", bearer(admin.getId())))
                .andExpect(status().isNotFound());
    }

    @Test
    void dependencyOnDeletedTicketReturns404() throws Exception {
        User admin = createUser("admin7", UserRole.ADMIN);
        Project project = createProject("proj7", admin);
        Ticket ticket = createTicket(project, TicketStatus.TODO, TicketPriority.LOW);
        Ticket blocker = createTicket(project, TicketStatus.TODO, TicketPriority.LOW);
        blocker.setDeleted(true);
        ticketRepository.save(blocker);

        mockMvc.perform(post("/tickets/" + ticket.getId() + "/dependencies")
                        .header("Authorization", bearer(admin.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"blockedBy\":" + blocker.getId() + "}"))
                .andExpect(status().isNotFound());
    }
}
