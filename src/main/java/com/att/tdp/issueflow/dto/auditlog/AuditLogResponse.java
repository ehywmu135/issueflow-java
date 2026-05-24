package com.att.tdp.issueflow.dto.auditlog;

import com.att.tdp.issueflow.entity.AuditLog;
import com.att.tdp.issueflow.enums.AuditAction;
import com.att.tdp.issueflow.enums.AuditActor;
import com.att.tdp.issueflow.enums.AuditEntityType;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class AuditLogResponse {

    private Long id;
    private AuditAction action;
    private AuditEntityType entityType;
    private Long entityId;
    private Long performedBy;
    private AuditActor actor;
    private LocalDateTime timestamp;

    public static AuditLogResponse from(AuditLog log) {
        return new AuditLogResponse(
                log.getId(),
                log.getAction(),
                log.getEntityType(),
                log.getEntityId(),
                log.getPerformedBy(),
                log.getActor(),
                log.getTimestamp()
        );
    }
}
