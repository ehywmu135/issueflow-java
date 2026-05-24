package com.att.tdp.issueflow.repository;

import com.att.tdp.issueflow.entity.TicketDependency;
import com.att.tdp.issueflow.enums.TicketStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TicketDependencyRepository extends JpaRepository<TicketDependency, Long> {

    List<TicketDependency> findByTicket_Id(Long ticketId);

    boolean existsByTicket_IdAndBlocker_Id(Long ticketId, Long blockerId);

    void deleteByTicket_IdAndBlocker_Id(Long ticketId, Long blockerId);

    boolean existsByTicket_IdAndBlocker_StatusNot(Long ticketId, TicketStatus status);
}
