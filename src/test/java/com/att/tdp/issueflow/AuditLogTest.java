package com.att.tdp.issueflow;

import com.att.tdp.issueflow.entity.Project;
import com.att.tdp.issueflow.entity.Ticket;
import com.att.tdp.issueflow.entity.User;
import com.att.tdp.issueflow.enums.AuditAction;
import com.att.tdp.issueflow.enums.AuditActor;
import com.att.tdp.issueflow.enums.AuditEntityType;
import com.att.tdp.issueflow.enums.TicketPriority;
import com.att.tdp.issueflow.enums.TicketStatus;
import com.att.tdp.issueflow.enums.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AuditLogTest extends BaseIntegrationTest {

    @Test
    void createTicketLogsAuditEntry() throws Exception {
        User admin = createUser("admin1", UserRole.ADMIN);
        Project project = createProject("proj1", admin);

        String body = """
                {"title":"Audit ticket","status":"TODO","priority":"LOW","type":"BUG","projectId":%d}
                """.formatted(project.getId());

        mockMvc.perform(post("/tickets")
                        .header("Authorization", bearer(admin.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk());

        boolean hasCreateEntry = auditLogRepository.findAll().stream()
                .anyMatch(log -> log.getAction() == AuditAction.CREATE
                        && log.getEntityType() == AuditEntityType.TICKET
                        && log.getActor() == AuditActor.USER
                        && log.getPerformedBy().equals(admin.getId()));

        assertThat(hasCreateEntry).isTrue();
    }

    @Test
    void updateTicketLogsAuditEntry() throws Exception {
        User admin = createUser("admin2", UserRole.ADMIN);
        Project project = createProject("proj2", admin);
        Ticket ticket = createTicket(project, TicketStatus.TODO, TicketPriority.LOW);

        mockMvc.perform(patch("/tickets/" + ticket.getId())
                        .header("Authorization", bearer(admin.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isOk());

        boolean hasUpdateEntry = auditLogRepository.findAll().stream()
                .anyMatch(log -> log.getAction() == AuditAction.UPDATE
                        && log.getEntityType() == AuditEntityType.TICKET
                        && log.getEntityId().equals(ticket.getId()));

        assertThat(hasUpdateEntry).isTrue();
    }

    @Test
    void deleteTicketLogsAuditEntry() throws Exception {
        User admin = createUser("admin3", UserRole.ADMIN);
        Project project = createProject("proj3", admin);
        Ticket ticket = createTicket(project, TicketStatus.TODO, TicketPriority.LOW);

        mockMvc.perform(delete("/tickets/" + ticket.getId())
                        .header("Authorization", bearer(admin.getId())))
                .andExpect(status().isOk());

        boolean hasDeleteEntry = auditLogRepository.findAll().stream()
                .anyMatch(log -> log.getAction() == AuditAction.DELETE
                        && log.getEntityType() == AuditEntityType.TICKET
                        && log.getEntityId().equals(ticket.getId()));

        assertThat(hasDeleteEntry).isTrue();
    }

    @Test
    void auditLogEndpointFiltersCorrectly() throws Exception {
        User admin = createUser("admin4", UserRole.ADMIN);
        Project project = createProject("proj4", admin);
        Ticket ticket = createTicket(project, TicketStatus.TODO, TicketPriority.LOW);

        mockMvc.perform(delete("/tickets/" + ticket.getId())
                        .header("Authorization", bearer(admin.getId())))
                .andExpect(status().isOk());

        mockMvc.perform(get("/audit-logs")
                        .param("entityType", "TICKET")
                        .param("entityId", String.valueOf(ticket.getId()))
                        .header("Authorization", bearer(admin.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[?(@.action == 'DELETE')]").exists());
    }

    @Test
    void createProjectLogsAuditEntry() throws Exception {
        User admin = createUser("admin5", UserRole.ADMIN);

        String body = """
                {"name":"Audited Project","description":"desc","ownerId":%d}
                """.formatted(admin.getId());

        mockMvc.perform(post("/projects")
                        .header("Authorization", bearer(admin.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk());

        boolean hasProjectCreateEntry = auditLogRepository.findAll().stream()
                .anyMatch(log -> log.getAction() == AuditAction.CREATE
                        && log.getEntityType() == AuditEntityType.PROJECT);

        assertThat(hasProjectCreateEntry).isTrue();
    }
}
