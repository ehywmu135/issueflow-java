package com.att.tdp.issueflow.repository;

import com.att.tdp.issueflow.entity.User;
import com.att.tdp.issueflow.enums.TicketStatus;
import com.att.tdp.issueflow.enums.UserRole;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
    Optional<User> findByUsername(String username);
    Optional<User> findByUsernameIgnoreCase(String username);

    @Query("""
            SELECT u FROM User u
            WHERE u.role = :role
            ORDER BY (
                SELECT COUNT(t) FROM Ticket t
                WHERE t.assignee.id = u.id
                  AND t.project.id = :projectId
                  AND t.status != :doneStatus
                  AND t.isDeleted = false
            ) ASC, u.createdAt ASC
            """)
    List<User> findLeastLoadedDeveloperInProject(
            @Param("role") UserRole role,
            @Param("projectId") Long projectId,
            @Param("doneStatus") TicketStatus doneStatus,
            Pageable pageable);
}
