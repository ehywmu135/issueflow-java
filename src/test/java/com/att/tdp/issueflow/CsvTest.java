package com.att.tdp.issueflow;

import com.att.tdp.issueflow.entity.Project;
import com.att.tdp.issueflow.entity.Ticket;
import com.att.tdp.issueflow.entity.User;
import com.att.tdp.issueflow.enums.TicketPriority;
import com.att.tdp.issueflow.enums.TicketStatus;
import com.att.tdp.issueflow.enums.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class CsvTest extends BaseIntegrationTest {

    @Test
    void exportTicketsToCsvContainsHeadersAndRows() throws Exception {
        User admin = createUser("admin1", UserRole.ADMIN);
        Project project = createProject("proj1", admin);
        Ticket ticket = createTicket(project, TicketStatus.TODO, TicketPriority.HIGH);

        String csv = mockMvc.perform(get("/tickets/export")
                        .param("projectId", String.valueOf(project.getId()))
                        .header("Authorization", bearer(admin.getId())))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(csv).contains("id,title,description,status,priority,type,assigneeId");
        assertThat(csv).contains(String.valueOf(ticket.getId()));
        assertThat(csv).contains("TODO");
        assertThat(csv).contains("HIGH");
    }

    @Test
    void exportExcludesSoftDeletedTickets() throws Exception {
        User admin = createUser("admin2", UserRole.ADMIN);
        Project project = createProject("proj2", admin);
        Ticket active = createTicket(project, TicketStatus.TODO, TicketPriority.LOW);
        Ticket deleted = createTicket(project, TicketStatus.TODO, TicketPriority.LOW);
        deleted.setDeleted(true);
        ticketRepository.save(deleted);

        String csv = mockMvc.perform(get("/tickets/export")
                        .param("projectId", String.valueOf(project.getId()))
                        .header("Authorization", bearer(admin.getId())))
                .andReturn().getResponse().getContentAsString();

        assertThat(csv).contains(String.valueOf(active.getId()));
        assertThat(csv).doesNotContain(String.valueOf(deleted.getId()));
    }

    @Test
    void importFromCsvCreatesTickets() throws Exception {
        User admin = createUser("admin3", UserRole.ADMIN);
        Project project = createProject("proj3", admin);

        String csvContent = "id,title,description,status,priority,type,assigneeId\n" +
                ",Imported Ticket 1,desc1,TODO,LOW,BUG,\n" +
                ",Imported Ticket 2,desc2,IN_PROGRESS,HIGH,FEATURE,\n";

        MockMultipartFile file = new MockMultipartFile(
                "file", "tickets.csv", "text/csv", csvContent.getBytes());

        mockMvc.perform(multipart("/tickets/import")
                        .file(file)
                        .param("projectId", String.valueOf(project.getId()))
                        .header("Authorization", bearer(admin.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created").value(2))
                .andExpect(jsonPath("$.failed").value(0));

        assertThat(ticketRepository.findByProject_IdAndIsDeletedFalse(project.getId())).hasSize(2);
    }

    @Test
    void importCsvWithInvalidRowReportsErrorAndContinuesValid() throws Exception {
        User admin = createUser("admin4", UserRole.ADMIN);
        Project project = createProject("proj4", admin);

        String csvContent = "id,title,description,status,priority,type,assigneeId\n" +
                ",Good Ticket,,TODO,LOW,BUG,\n" +
                ",,missing title,INVALID_STATUS,LOW,BUG,\n";

        MockMultipartFile file = new MockMultipartFile(
                "file", "tickets.csv", "text/csv", csvContent.getBytes());

        mockMvc.perform(multipart("/tickets/import")
                        .file(file)
                        .param("projectId", String.valueOf(project.getId()))
                        .header("Authorization", bearer(admin.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created").value(1))
                .andExpect(jsonPath("$.failed").value(1))
                .andExpect(jsonPath("$.errors").isArray())
                .andExpect(jsonPath("$.errors.length()").value(1));
    }

    @Test
    void exportFromDeletedProjectReturns404() throws Exception {
        User admin = createUser("admin5", UserRole.ADMIN);
        Project project = createProject("proj5", admin);
        project.setDeleted(true);
        projectRepository.save(project);

        mockMvc.perform(get("/tickets/export")
                        .param("projectId", String.valueOf(project.getId()))
                        .header("Authorization", bearer(admin.getId())))
                .andExpect(status().isNotFound());
    }
}
