package com.att.tdp.issueflow.service;

import com.att.tdp.issueflow.dto.auditlog.AuditLogResponse;
import com.att.tdp.issueflow.entity.AuditLog;
import com.att.tdp.issueflow.enums.AuditAction;
import com.att.tdp.issueflow.enums.AuditActor;
import com.att.tdp.issueflow.enums.AuditEntityType;
import com.att.tdp.issueflow.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Append-only audit log service.
 *
 * Every state-changing API action (create, update, delete, restore) and every system-
 * initiated action (auto-assign, auto-escalate) calls {@link #log} to persist an entry.
 * The {@link #getAll} method dynamically builds a JPA Specification so any combination
 * of entity type, entity ID, action, and actor can be filtered without a separate query
 * per combination.
 */
@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public void log(AuditAction action, AuditEntityType entityType,
                    Long entityId, Long performedBy, AuditActor actor) {
        AuditLog entry = new AuditLog();
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setPerformedBy(performedBy);
        entry.setActor(actor);
        auditLogRepository.save(entry);
    }

    public List<AuditLogResponse> getAll(AuditEntityType entityType, Long entityId,
                                          AuditAction action, AuditActor actor) {
        Specification<AuditLog> spec = Specification.where(null);

        if (entityType != null) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("entityType"), entityType));
        }
        if (entityId != null) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("entityId"), entityId));
        }
        if (action != null) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("action"), action));
        }
        if (actor != null) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("actor"), actor));
        }

        return auditLogRepository.findAll(spec).stream()
                .map(AuditLogResponse::from)
                .toList();
    }
}
