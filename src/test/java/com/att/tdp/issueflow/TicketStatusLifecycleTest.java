package com.att.tdp.issueflow;

import com.att.tdp.issueflow.entity.Project;
import com.att.tdp.issueflow.entity.Ticket;
import com.att.tdp.issueflow.entity.TicketDependency;
import com.att.tdp.issueflow.entity.User;
import com.att.tdp.issueflow.enums.TicketPriority;
import com.att.tdp.issueflow.enums.TicketStatus;
import com.att.tdp.issueflow.enums.TicketType;
import com.att.tdp.issueflow.enums.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TicketStatusLifecycleTest extends BaseIntegrationTest {

    @Test
    void forwardTransitionAllowed() throws Exception {
        User admin = createUser("admin1", UserRole.ADMIN);
        Project project = createProject("proj1", admin);
        Ticket ticket = createTicket(project, TicketStatus.TODO, TicketPriority.LOW);

        mockMvc.perform(patch("/tickets/" + ticket.getId())
                        .header("Authorization", bearer(admin.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
    }

    @Test
    void backwardTransitionRejected() throws Exception {
        User admin = createUser("admin2", UserRole.ADMIN);
        Project project = createProject("proj2", admin);
        Ticket ticket = createTicket(project, TicketStatus.IN_PROGRESS, TicketPriority.LOW);

        mockMvc.perform(patch("/tickets/" + ticket.getId())
                        .header("Authorization", bearer(admin.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"TODO\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void updateOnDoneTicketRejected() throws Exception {
        User admin = createUser("admin3", UserRole.ADMIN);
        Project project = createProject("proj3", admin);
        Ticket ticket = createTicket(project, TicketStatus.DONE, TicketPriority.LOW);

        mockMvc.perform(patch("/tickets/" + ticket.getId())
                        .header("Authorization", bearer(admin.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"New Title\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void cannotTransitionToDoneWithUnresolvedBlocker() throws Exception {
        User admin = createUser("admin4", UserRole.ADMIN);
        Project project = createProject("proj4", admin);

        Ticket blocker = createTicket(project, TicketStatus.IN_PROGRESS, TicketPriority.LOW);
        Ticket ticket = createTicket(project, TicketStatus.IN_REVIEW, TicketPriority.LOW);

        TicketDependency dep = new TicketDependency();
        dep.setTicket(ticket);
        dep.setBlocker(blocker);
        ticketDependencyRepository.save(dep);

        mockMvc.perform(patch("/tickets/" + ticket.getId())
                        .header("Authorization", bearer(admin.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DONE\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void fullForwardLifecycleSucceeds() throws Exception {
        User admin = createUser("admin5", UserRole.ADMIN);
        Project project = createProject("proj5", admin);
        Ticket ticket = createTicket(project, TicketStatus.TODO, TicketPriority.LOW);
        String auth = bearer(admin.getId());
        Long id = ticket.getId();

        for (String status : new String[]{"IN_PROGRESS", "IN_REVIEW", "DONE"}) {
            mockMvc.perform(patch("/tickets/" + id)
                            .header("Authorization", auth)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"status\":\"" + status + "\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value(status));
        }
    }
}
