package com.att.tdp.issueflow.service;

import com.att.tdp.issueflow.dto.ticket.CreateTicketRequest;
import com.att.tdp.issueflow.dto.ticket.TicketResponse;
import com.att.tdp.issueflow.dto.ticket.UpdateTicketRequest;
import com.att.tdp.issueflow.entity.Project;
import com.att.tdp.issueflow.entity.Ticket;
import com.att.tdp.issueflow.entity.User;
import com.att.tdp.issueflow.enums.AuditAction;
import com.att.tdp.issueflow.enums.AuditActor;
import com.att.tdp.issueflow.enums.AuditEntityType;
import com.att.tdp.issueflow.enums.TicketStatus;
import com.att.tdp.issueflow.enums.UserRole;
import com.att.tdp.issueflow.exception.BadRequestException;
import com.att.tdp.issueflow.exception.ForbiddenException;
import com.att.tdp.issueflow.exception.ResourceNotFoundException;
import com.att.tdp.issueflow.repository.ProjectRepository;
import com.att.tdp.issueflow.repository.TicketDependencyRepository;
import com.att.tdp.issueflow.repository.TicketRepository;
import com.att.tdp.issueflow.repository.UserRepository;
import com.att.tdp.issueflow.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TicketService {

    private final TicketRepository ticketRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;
    private final TicketDependencyRepository ticketDependencyRepository;

    public List<TicketResponse> getAllByProject(Long projectId) {
        findProjectOrThrow(projectId);
        return ticketRepository.findByProject_IdAndIsDeletedFalse(projectId).stream()
                .map(TicketResponse::from)
                .toList();
    }

    public TicketResponse getById(Long ticketId) {
        return TicketResponse.from(findTicketOrThrow(ticketId));
    }

    public TicketResponse create(CreateTicketRequest req) {
        Project project = findProjectOrThrow(req.getProjectId());

        Ticket ticket = new Ticket();
        ticket.setTitle(req.getTitle());
        ticket.setDescription(req.getDescription());
        ticket.setStatus(req.getStatus());
        ticket.setPriority(req.getPriority());
        ticket.setType(req.getType());
        ticket.setProject(project);
        ticket.setDueDate(req.getDueDate());
        ticket.setOverdue(false);

        if (req.getAssigneeId() != null) {
            ticket.setAssignee(findUserOrThrow(req.getAssigneeId()));
        } else {
            List<User> candidates = userRepository.findLeastLoadedDeveloperInProject(
                    UserRole.DEVELOPER, req.getProjectId(), TicketStatus.DONE, PageRequest.of(0, 1));
            if (!candidates.isEmpty()) {
                ticket.setAssignee(candidates.get(0));
            }
        }

        Ticket saved = ticketRepository.save(ticket);
        auditLogService.log(AuditAction.CREATE, AuditEntityType.TICKET, saved.getId(), SecurityUtils.getCurrentUserId(), AuditActor.USER);

        if (req.getAssigneeId() == null && saved.getAssignee() != null) {
            auditLogService.log(AuditAction.AUTO_ASSIGN, AuditEntityType.TICKET, saved.getId(), null, AuditActor.SYSTEM);
        }

        return TicketResponse.from(saved);
    }

    public TicketResponse update(Long ticketId, UpdateTicketRequest req) {
        Ticket ticket = findTicketOrThrow(ticketId);

        if (ticket.getStatus() == TicketStatus.DONE) {
            throw new BadRequestException("Cannot update a completed ticket");
        }

        if (req.getStatus() != null) {
            if (req.getStatus().ordinal() < ticket.getStatus().ordinal()) {
                throw new BadRequestException(
                        "Invalid status transition: cannot move from " + ticket.getStatus() + " to " + req.getStatus());
            }
            if (req.getStatus() == TicketStatus.DONE &&
                    ticketDependencyRepository.existsByTicket_IdAndBlocker_StatusNot(ticketId, TicketStatus.DONE)) {
                throw new BadRequestException("Cannot close ticket with unresolved blocker dependencies");
            }
            ticket.setStatus(req.getStatus());
        }

        if (req.getTitle() != null) ticket.setTitle(req.getTitle());
        if (req.getDescription() != null) ticket.setDescription(req.getDescription());
        if (req.getPriority() != null) {
            ticket.setPriority(req.getPriority());
            ticket.setOverdue(false);
        }
        if (req.getDueDate() != null) ticket.setDueDate(req.getDueDate());

        if (req.getAssigneeId() != null) {
            ticket.setAssignee(findUserOrThrow(req.getAssigneeId()));
        }

        Ticket saved = ticketRepository.save(ticket);
        auditLogService.log(AuditAction.UPDATE, AuditEntityType.TICKET, ticketId, SecurityUtils.getCurrentUserId(), AuditActor.USER);
        return TicketResponse.from(saved);
    }

    public void delete(Long ticketId) {
        Ticket ticket = findTicketOrThrow(ticketId);
        ticket.setDeleted(true);
        ticketRepository.save(ticket);
        auditLogService.log(AuditAction.DELETE, AuditEntityType.TICKET, ticketId, SecurityUtils.getCurrentUserId(), AuditActor.USER);
    }

    public List<TicketResponse> getDeleted(Long projectId) {
        requireAdmin();
        findProjectOrThrow(projectId);
        return ticketRepository.findByProject_IdAndIsDeletedTrue(projectId).stream()
                .map(TicketResponse::from)
                .toList();
    }

    public void restore(Long ticketId) {
        requireAdmin();
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found with id: " + ticketId));
        if (!ticket.isDeleted()) {
            throw new BadRequestException("Ticket is not deleted");
        }
        ticket.setDeleted(false);
        ticketRepository.save(ticket);
        auditLogService.log(AuditAction.RESTORE, AuditEntityType.TICKET, ticketId, SecurityUtils.getCurrentUserId(), AuditActor.USER);
    }

    private void requireAdmin() {
        User user = userRepository.findById(SecurityUtils.getCurrentUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (user.getRole() != UserRole.ADMIN) {
            throw new ForbiddenException("This action requires ADMIN role");
        }
    }

    private Ticket findTicketOrThrow(Long id) {
        Ticket ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found with id: " + id));
        if (ticket.isDeleted()) throw new ResourceNotFoundException("Ticket not found with id: " + id);
        return ticket;
    }

    private Project findProjectOrThrow(Long id) {
        return projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + id));
    }

    private User findUserOrThrow(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }
}
