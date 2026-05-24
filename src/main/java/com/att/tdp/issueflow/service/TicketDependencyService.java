package com.att.tdp.issueflow.service;

import com.att.tdp.issueflow.dto.dependency.AddDependencyRequest;
import com.att.tdp.issueflow.dto.dependency.DependencyResponse;
import com.att.tdp.issueflow.entity.Ticket;
import com.att.tdp.issueflow.entity.TicketDependency;
import com.att.tdp.issueflow.exception.BadRequestException;
import com.att.tdp.issueflow.exception.ConflictException;
import com.att.tdp.issueflow.exception.ResourceNotFoundException;
import com.att.tdp.issueflow.repository.TicketDependencyRepository;
import com.att.tdp.issueflow.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Manages blocker relationships between tickets within the same project.
 *
 * Enforces three invariants before persisting a dependency: a ticket cannot block itself,
 * both tickets must belong to the same project, and the same dependency cannot be added
 * twice. Soft-deleted tickets are treated as non-existent (404) so orphaned dependencies
 * cannot be created against deleted records.
 */
@Service
@RequiredArgsConstructor
public class TicketDependencyService {

    private final TicketDependencyRepository dependencyRepository;
    private final TicketRepository ticketRepository;

    public void addDependency(Long ticketId, AddDependencyRequest req) {
        Ticket ticket = findTicketOrThrow(ticketId);
        Ticket blocker = findTicketOrThrow(req.getBlockedBy());

        if (ticketId.equals(req.getBlockedBy())) {
            throw new BadRequestException("A ticket cannot be blocked by itself");
        }

        if (!ticket.getProject().getId().equals(blocker.getProject().getId())) {
            throw new BadRequestException("Both tickets must belong to the same project");
        }

        if (dependencyRepository.existsByTicket_IdAndBlocker_Id(ticketId, req.getBlockedBy())) {
            throw new ConflictException("Dependency already exists");
        }

        TicketDependency dep = new TicketDependency();
        dep.setTicket(ticket);
        dep.setBlocker(blocker);
        dependencyRepository.save(dep);
    }

    public List<DependencyResponse> getDependencies(Long ticketId) {
        findTicketOrThrow(ticketId);
        return dependencyRepository.findByTicket_Id(ticketId).stream()
                .map(d -> DependencyResponse.from(d.getBlocker()))
                .toList();
    }

    @Transactional
    public void removeDependency(Long ticketId, Long blockerId) {
        findTicketOrThrow(ticketId);
        findTicketOrThrow(blockerId);

        if (!dependencyRepository.existsByTicket_IdAndBlocker_Id(ticketId, blockerId)) {
            throw new ResourceNotFoundException("Dependency not found");
        }

        dependencyRepository.deleteByTicket_IdAndBlocker_Id(ticketId, blockerId);
    }

    private Ticket findTicketOrThrow(Long id) {
        Ticket ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found with id: " + id));
        if (ticket.isDeleted()) throw new ResourceNotFoundException("Ticket not found with id: " + id);
        return ticket;
    }
}
