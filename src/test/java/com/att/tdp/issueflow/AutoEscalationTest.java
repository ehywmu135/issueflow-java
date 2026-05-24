package com.att.tdp.issueflow;

import com.att.tdp.issueflow.entity.Project;
import com.att.tdp.issueflow.entity.Ticket;
import com.att.tdp.issueflow.entity.User;
import com.att.tdp.issueflow.enums.AuditAction;
import com.att.tdp.issueflow.enums.AuditActor;
import com.att.tdp.issueflow.enums.TicketPriority;
import com.att.tdp.issueflow.enums.TicketStatus;
import com.att.tdp.issueflow.enums.UserRole;
import com.att.tdp.issueflow.scheduler.EscalationScheduler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class AutoEscalationTest extends BaseIntegrationTest {

    @Autowired
    private EscalationScheduler escalationScheduler;

    @Test
    void lowPriorityEscalatesToMedium() {
        User admin = createUser("admin1", UserRole.ADMIN);
        Project project = createProject("proj1", admin);

        Ticket ticket = createTicket(project, TicketStatus.IN_PROGRESS, TicketPriority.LOW);
        ticket.setDueDate(LocalDateTime.now().minusDays(1));
        ticketRepository.save(ticket);

        escalationScheduler.escalateOverdueTickets();

        Ticket updated = ticketRepository.findById(ticket.getId()).orElseThrow();
        assertThat(updated.getPriority()).isEqualTo(TicketPriority.MEDIUM);
    }

    @Test
    void mediumEscalatesToHigh() {
        User admin = createUser("admin2", UserRole.ADMIN);
        Project project = createProject("proj2", admin);

        Ticket ticket = createTicket(project, TicketStatus.IN_PROGRESS, TicketPriority.MEDIUM);
        ticket.setDueDate(LocalDateTime.now().minusDays(1));
        ticketRepository.save(ticket);

        escalationScheduler.escalateOverdueTickets();

        Ticket updated = ticketRepository.findById(ticket.getId()).orElseThrow();
        assertThat(updated.getPriority()).isEqualTo(TicketPriority.HIGH);
    }

    @Test
    void criticalOverdueTicketSetsIsOverdueFlag() {
        User admin = createUser("admin3", UserRole.ADMIN);
        Project project = createProject("proj3", admin);

        Ticket ticket = createTicket(project, TicketStatus.IN_PROGRESS, TicketPriority.CRITICAL);
        ticket.setDueDate(LocalDateTime.now().minusDays(1));
        ticketRepository.save(ticket);

        escalationScheduler.escalateOverdueTickets();

        Ticket updated = ticketRepository.findById(ticket.getId()).orElseThrow();
        assertThat(updated.getPriority()).isEqualTo(TicketPriority.CRITICAL);
        assertThat(updated.isOverdue()).isTrue();
    }

    @Test
    void doneTicketIsNotEscalated() {
        User admin = createUser("admin4", UserRole.ADMIN);
        Project project = createProject("proj4", admin);

        Ticket ticket = createTicket(project, TicketStatus.DONE, TicketPriority.LOW);
        ticket.setDueDate(LocalDateTime.now().minusDays(1));
        ticketRepository.save(ticket);

        escalationScheduler.escalateOverdueTickets();

        Ticket updated = ticketRepository.findById(ticket.getId()).orElseThrow();
        assertThat(updated.getPriority()).isEqualTo(TicketPriority.LOW);
    }

    @Test
    void ticketWithoutDueDateIsNotEscalated() {
        User admin = createUser("admin5", UserRole.ADMIN);
        Project project = createProject("proj5", admin);

        Ticket ticket = createTicket(project, TicketStatus.IN_PROGRESS, TicketPriority.LOW);
        // no dueDate set
        ticketRepository.save(ticket);

        escalationScheduler.escalateOverdueTickets();

        Ticket updated = ticketRepository.findById(ticket.getId()).orElseThrow();
        assertThat(updated.getPriority()).isEqualTo(TicketPriority.LOW);
    }

    @Test
    void escalationLogsSystemAuditEntry() {
        User admin = createUser("admin6", UserRole.ADMIN);
        Project project = createProject("proj6", admin);

        Ticket ticket = createTicket(project, TicketStatus.IN_PROGRESS, TicketPriority.LOW);
        ticket.setDueDate(LocalDateTime.now().minusDays(1));
        ticketRepository.save(ticket);

        escalationScheduler.escalateOverdueTickets();

        boolean hasEscalateEntry = auditLogRepository.findAll().stream()
                .anyMatch(log -> log.getAction() == AuditAction.AUTO_ESCALATE
                        && log.getActor() == AuditActor.SYSTEM
                        && log.getPerformedBy() == null
                        && log.getEntityId().equals(ticket.getId()));

        assertThat(hasEscalateEntry).isTrue();
    }
}
