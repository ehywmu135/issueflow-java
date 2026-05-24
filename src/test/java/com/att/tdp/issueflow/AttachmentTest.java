package com.att.tdp.issueflow;

import com.att.tdp.issueflow.entity.Attachment;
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

class AttachmentTest extends BaseIntegrationTest {

    @Test
    void uploadAllowedTypeSucceeds() throws Exception {
        User admin = createUser("admin1", UserRole.ADMIN);
        Project project = createProject("proj1", admin);
        Ticket ticket = createTicket(project, TicketStatus.TODO, TicketPriority.LOW);

        MockMultipartFile file = new MockMultipartFile(
                "file", "test.png", "image/png", "PNG content".getBytes());

        mockMvc.perform(multipart("/tickets/" + ticket.getId() + "/attachments")
                        .file(file)
                        .header("Authorization", bearer(admin.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.filename").value("test.png"))
                .andExpect(jsonPath("$.contentType").value("image/png"));
    }

    @Test
    void uploadPdfSucceeds() throws Exception {
        User admin = createUser("admin2", UserRole.ADMIN);
        Project project = createProject("proj2", admin);
        Ticket ticket = createTicket(project, TicketStatus.TODO, TicketPriority.LOW);

        MockMultipartFile file = new MockMultipartFile(
                "file", "doc.pdf", "application/pdf", "PDF content".getBytes());

        mockMvc.perform(multipart("/tickets/" + ticket.getId() + "/attachments")
                        .file(file)
                        .header("Authorization", bearer(admin.getId())))
                .andExpect(status().isOk());
    }

    @Test
    void uploadDisallowedTypeReturns400() throws Exception {
        User admin = createUser("admin3", UserRole.ADMIN);
        Project project = createProject("proj3", admin);
        Ticket ticket = createTicket(project, TicketStatus.TODO, TicketPriority.LOW);

        MockMultipartFile file = new MockMultipartFile(
                "file", "script.exe", "application/octet-stream", "binary".getBytes());

        mockMvc.perform(multipart("/tickets/" + ticket.getId() + "/attachments")
                        .file(file)
                        .header("Authorization", bearer(admin.getId())))
                .andExpect(status().isBadRequest());
    }

    @Test
    void uploadToNonExistentTicketReturns404() throws Exception {
        User admin = createUser("admin4", UserRole.ADMIN);

        MockMultipartFile file = new MockMultipartFile(
                "file", "test.png", "image/png", "data".getBytes());

        mockMvc.perform(multipart("/tickets/999999/attachments")
                        .file(file)
                        .header("Authorization", bearer(admin.getId())))
                .andExpect(status().isNotFound());
    }

    @Test
    void uploadToSoftDeletedTicketReturns404() throws Exception {
        User admin = createUser("admin5", UserRole.ADMIN);
        Project project = createProject("proj5", admin);
        Ticket ticket = createTicket(project, TicketStatus.TODO, TicketPriority.LOW);
        ticket.setDeleted(true);
        ticketRepository.save(ticket);

        MockMultipartFile file = new MockMultipartFile(
                "file", "test.png", "image/png", "data".getBytes());

        mockMvc.perform(multipart("/tickets/" + ticket.getId() + "/attachments")
                        .file(file)
                        .header("Authorization", bearer(admin.getId())))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteAttachmentSucceeds() throws Exception {
        User admin = createUser("admin6", UserRole.ADMIN);
        Project project = createProject("proj6", admin);
        Ticket ticket = createTicket(project, TicketStatus.TODO, TicketPriority.LOW);
        String auth = bearer(admin.getId());

        MockMultipartFile file = new MockMultipartFile(
                "file", "test.txt", "text/plain", "hello".getBytes());

        String response = mockMvc.perform(multipart("/tickets/" + ticket.getId() + "/attachments")
                        .file(file)
                        .header("Authorization", auth))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        Long attachmentId = objectMapper.readTree(response).get("id").asLong();

        mockMvc.perform(delete("/tickets/" + ticket.getId() + "/attachments/" + attachmentId)
                        .header("Authorization", auth))
                .andExpect(status().isOk());

        assertThat(attachmentRepository.findById(attachmentId)).isEmpty();
    }

    @Test
    void deleteAttachmentFromWrongTicketReturns400() throws Exception {
        User admin = createUser("admin7", UserRole.ADMIN);
        Project project = createProject("proj7", admin);
        Ticket ticket1 = createTicket(project, TicketStatus.TODO, TicketPriority.LOW);
        Ticket ticket2 = createTicket(project, TicketStatus.TODO, TicketPriority.LOW);
        String auth = bearer(admin.getId());

        MockMultipartFile file = new MockMultipartFile(
                "file", "test.txt", "text/plain", "hello".getBytes());

        String response = mockMvc.perform(multipart("/tickets/" + ticket1.getId() + "/attachments")
                        .file(file)
                        .header("Authorization", auth))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        Long attachmentId = objectMapper.readTree(response).get("id").asLong();

        // Try to delete via ticket2's path — should fail
        mockMvc.perform(delete("/tickets/" + ticket2.getId() + "/attachments/" + attachmentId)
                        .header("Authorization", auth))
                .andExpect(status().isBadRequest());
    }
}
