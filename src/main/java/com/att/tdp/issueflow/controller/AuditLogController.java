package com.att.tdp.issueflow.controller;

import com.att.tdp.issueflow.dto.auditlog.AuditLogResponse;
import com.att.tdp.issueflow.enums.AuditAction;
import com.att.tdp.issueflow.enums.AuditActor;
import com.att.tdp.issueflow.enums.AuditEntityType;
import com.att.tdp.issueflow.service.AuditLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST controller exposing the audit log with optional multi-field filtering.
 *
 * All four filter parameters (entityType, entityId, action, actor) are optional and
 * can be combined freely. The service builds a JPA Specification dynamically so no
 * separate query method is needed per filter combination.
 */
@RestController
@RequestMapping("/audit-logs")
@RequiredArgsConstructor
public class AuditLogController {

    private final AuditLogService auditLogService;

    @GetMapping
    public List<AuditLogResponse> getAll(
            @RequestParam(required = false) AuditEntityType entityType,
            @RequestParam(required = false) Long entityId,
            @RequestParam(required = false) AuditAction action,
            @RequestParam(required = false) AuditActor actor) {
        return auditLogService.getAll(entityType, entityId, action, actor);
    }
}
