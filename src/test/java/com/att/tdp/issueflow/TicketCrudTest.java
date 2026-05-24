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

class TicketCrudTest extends BaseIntegrationTest {

    @Test
    void createTicketReturnsCorrectFields() throws Exception {
        User admin = createUser("admin1", UserRole.ADMIN);
        Project project = createProject("proj1", admin);

        mockMvc.perform(post("/tickets")
                        .header("Authorization", bearer(admin.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"My Ticket","description":"desc","status":"TODO",
                                 "priority":"HIGH","type":"FEATURE","projectId":%d}
                                """.formatted(project.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("My Ticket"))
                .andExpect(jsonPath("$.status").value("TODO"))
                .andExpect(jsonPath("$.priority").value("HIGH"))
                .andExpect(jsonPath("$.type").value("FEATURE"))
                .andExpect(jsonPath("$.projectId").value(project.getId()))
                .andExpect(jsonPath("$.isOverdue").value(false));
    }

    @Test
    void createTicketMissingTitleReturns400() throws Exception {
        User admin = createUser("admin2", UserRole.ADMIN);
        Project project = createProject("proj2", admin);

        mockMvc.perform(post("/tickets")
                        .header("Authorization", bearer(admin.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"TODO","priority":"LOW","type":"BUG","projectId":%d}
                                """.formatted(project.getId())))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createTicketWithNonExistentProjectReturns404() throws Exception {
        User admin = createUser("admin3", UserRole.ADMIN);

        mockMvc.perform(post("/tickets")
                        .header("Authorization", bearer(admin.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"T","status":"TODO","priority":"LOW","type":"BUG","projectId":999999}
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void getTicketByIdReturnsTicket() throws Exception {
        User admin = createUser("admin4", UserRole.ADMIN);
        Project project = createProject("proj4", admin);
        Ticket ticket = createTicket(project, TicketStatus.TODO, TicketPriority.LOW);

        mockMvc.perform(get("/tickets/" + ticket.getId())
                        .header("Authorization", bearer(admin.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ticket.getId()))
                .andExpect(jsonPath("$.projectId").value(project.getId()));
    }

    @Test
    void getTicketsByProjectReturnsOnlyNonDeleted() throws Exception {
        User admin = createUser("admin5", UserRole.ADMIN);
        Project project = createProject("proj5", admin);
        Ticket active = createTicket(project, TicketStatus.TODO, TicketPriority.LOW);
        Ticket deleted = createTicket(project, TicketStatus.TODO, TicketPriority.LOW);
        deleted.setDeleted(true);
        ticketRepository.save(deleted);

        mockMvc.perform(get("/tickets")
                        .param("projectId", String.valueOf(project.getId()))
                        .header("Authorization", bearer(admin.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(active.getId()));
    }

    @Test
    void createTicketMissingStatusReturns400() throws Exception {
        User admin = createUser("admin6", UserRole.ADMIN);
        Project project = createProject("proj6", admin);

        mockMvc.perform(post("/tickets")
                        .header("Authorization", bearer(admin.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"T","priority":"LOW","type":"BUG","projectId":%d}
                                """.formatted(project.getId())))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createTicketWithDueDateSetsField() throws Exception {
        User admin = createUser("admin7", UserRole.ADMIN);
        Project project = createProject("proj7", admin);

        mockMvc.perform(post("/tickets")
                        .header("Authorization", bearer(admin.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Deadline","status":"TODO","priority":"LOW","type":"BUG",
                                 "projectId":%d,"dueDate":"2027-01-01T00:00:00"}
                                """.formatted(project.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dueDate").isNotEmpty());
    }
}
