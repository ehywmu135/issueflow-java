package com.att.tdp.issueflow.scheduler;

import com.att.tdp.issueflow.entity.Ticket;
import com.att.tdp.issueflow.enums.AuditAction;
import com.att.tdp.issueflow.enums.AuditActor;
import com.att.tdp.issueflow.enums.AuditEntityType;
import com.att.tdp.issueflow.enums.TicketPriority;
import com.att.tdp.issueflow.enums.TicketStatus;
import com.att.tdp.issueflow.repository.TicketRepository;
import com.att.tdp.issueflow.service.AuditLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
public class EscalationScheduler {

    private final TicketRepository ticketRepository;
    private final AuditLogService auditLogService;

    @Scheduled(fixedRateString = "${escalation.interval-ms:60000}")
    @Transactional
    public void escalateOverdueTickets() {
        List<Ticket> overdueTickets = ticketRepository.findOverdueTickets(TicketStatus.DONE, LocalDateTime.now());

        for (Ticket ticket : overdueTickets) {
            TicketPriority current = ticket.getPriority();

            if (current == TicketPriority.CRITICAL) {
                if (!ticket.isOverdue()) {
                    ticket.setOverdue(true);
                    ticketRepository.save(ticket);
                    auditLogService.log(AuditAction.AUTO_ESCALATE, AuditEntityType.TICKET,
                            ticket.getId(), null, AuditActor.SYSTEM);
                }
            } else {
                TicketPriority next = TicketPriority.values()[current.ordinal() + 1];
                ticket.setPriority(next);
                ticketRepository.save(ticket);
                auditLogService.log(AuditAction.AUTO_ESCALATE, AuditEntityType.TICKET,
                        ticket.getId(), null, AuditActor.SYSTEM);
            }
        }
    }
}
