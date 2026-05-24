package com.att.tdp.issueflow;

import com.att.tdp.issueflow.entity.Project;
import com.att.tdp.issueflow.entity.Ticket;
import com.att.tdp.issueflow.entity.User;
import com.att.tdp.issueflow.enums.AuditAction;
import com.att.tdp.issueflow.enums.AuditActor;
import com.att.tdp.issueflow.enums.TicketPriority;
import com.att.tdp.issueflow.enums.TicketStatus;
import com.att.tdp.issueflow.enums.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AutoAssignmentTest extends BaseIntegrationTest {

    @Test
    void autoAssignsToOnlyDeveloper() throws Exception {
        User admin = createUser("admin1", UserRole.ADMIN);
        User dev = createUser("dev1", UserRole.DEVELOPER);
        Project project = createProject("proj1", admin);

        String body = """
                {"title":"New Ticket","status":"TODO","priority":"LOW","type":"BUG","projectId":%d}
                """.formatted(project.getId());

        mockMvc.perform(post("/tickets")
                        .header("Authorization", bearer(admin.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assigneeId").value(dev.getId()));
    }

    @Test
    void explicitAssigneeIsRespected() throws Exception {
        User admin = createUser("admin2", UserRole.ADMIN);
        User dev1 = createUser("dev2a", UserRole.DEVELOPER);
        User dev2 = createUser("dev2b", UserRole.DEVELOPER);
        Project project = createProject("proj2", admin);

        String body = """
                {"title":"Manual","status":"TODO","priority":"LOW","type":"BUG","projectId":%d,"assigneeId":%d}
                """.formatted(project.getId(), dev2.getId());

        mockMvc.perform(post("/tickets")
                        .header("Authorization", bearer(admin.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assigneeId").value(dev2.getId()));
    }

    @Test
    void noDevsLeaveAssigneeNull() throws Exception {
        User admin = createUser("admin3", UserRole.ADMIN);
        Project project = createProject("proj3", admin);

        String body = """
                {"title":"No Dev Ticket","status":"TODO","priority":"LOW","type":"BUG","projectId":%d}
                """.formatted(project.getId());

        mockMvc.perform(post("/tickets")
                        .header("Authorization", bearer(admin.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assigneeId").isEmpty());
    }

    @Test
    void autoAssignCreatesSystemAuditEntry() throws Exception {
        User admin = createUser("admin4", UserRole.ADMIN);
        createUser("dev4", UserRole.DEVELOPER);
        Project project = createProject("proj4", admin);

        String body = """
                {"title":"Audit Test","status":"TODO","priority":"LOW","type":"BUG","projectId":%d}
                """.formatted(project.getId());

        mockMvc.perform(post("/tickets")
                        .header("Authorization", bearer(admin.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk());

        boolean hasAutoAssignEntry = auditLogRepository.findAll().stream()
                .anyMatch(log -> log.getAction() == AuditAction.AUTO_ASSIGN
                        && log.getActor() == AuditActor.SYSTEM
                        && log.getPerformedBy() == null);

        assertThat(hasAutoAssignEntry).isTrue();
    }

    @Test
    void leastLoadedDeveloperIsChosen() throws Exception {
        User admin = createUser("admin5", UserRole.ADMIN);
        User dev1 = createUser("dev5a", UserRole.DEVELOPER);
        User dev2 = createUser("dev5b", UserRole.DEVELOPER);
        Project project = createProject("proj5", admin);

        // Give dev1 one existing non-DONE ticket in the project
        Ticket existing = createTicket(project, TicketStatus.IN_PROGRESS, TicketPriority.LOW);
        existing.setAssignee(dev1);
        ticketRepository.save(existing);

        String body = """
                {"title":"New Ticket","status":"TODO","priority":"LOW","type":"BUG","projectId":%d}
                """.formatted(project.getId());

        // dev2 has 0 tickets, dev1 has 1 — new ticket should go to dev2
        mockMvc.perform(post("/tickets")
                        .header("Authorization", bearer(admin.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assigneeId").value(dev2.getId()));
    }
}
