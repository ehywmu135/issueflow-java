package com.att.tdp.issueflow.repository;

import com.att.tdp.issueflow.entity.Ticket;
import com.att.tdp.issueflow.enums.TicketStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Data access for {@link com.att.tdp.issueflow.entity.Ticket} records.
 *
 * Soft-delete filtering is baked into the derived method names ({@code IsDeletedFalse/True}).
 * The custom JPQL queries support auto-escalation (find overdue non-DONE tickets) and
 * workload reporting (count open tickets per assignee in a project).
 */
public interface TicketRepository extends JpaRepository<Ticket, Long> {
    List<Ticket> findByProject_IdAndIsDeletedFalse(Long projectId);
    List<Ticket> findByProject_IdAndIsDeletedTrue(Long projectId);

    /** Returns non-deleted, non-DONE tickets whose dueDate is before {@code now}. */
    @Query("SELECT t FROM Ticket t WHERE t.isDeleted = false AND t.status != :status AND t.dueDate IS NOT NULL AND t.dueDate < :now")
    List<Ticket> findOverdueTickets(@Param("status") TicketStatus status, @Param("now") LocalDateTime now);

    long countByAssignee_IdAndProject_IdAndStatusNotAndIsDeletedFalse(Long assigneeId, Long projectId, TicketStatus status);
}
