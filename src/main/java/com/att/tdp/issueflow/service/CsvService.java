package com.att.tdp.issueflow.service;

import com.att.tdp.issueflow.dto.csv.ImportResultResponse;
import com.att.tdp.issueflow.entity.Project;
import com.att.tdp.issueflow.entity.Ticket;
import com.att.tdp.issueflow.enums.AuditAction;
import com.att.tdp.issueflow.enums.AuditActor;
import com.att.tdp.issueflow.enums.AuditEntityType;
import com.att.tdp.issueflow.enums.TicketPriority;
import com.att.tdp.issueflow.enums.TicketStatus;
import com.att.tdp.issueflow.enums.TicketType;
import com.att.tdp.issueflow.exception.ResourceNotFoundException;
import com.att.tdp.issueflow.repository.ProjectRepository;
import com.att.tdp.issueflow.repository.TicketRepository;
import com.att.tdp.issueflow.repository.UserRepository;
import com.att.tdp.issueflow.security.SecurityUtils;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;

/**
 * Handles CSV bulk export and import of tickets for a project.
 *
 * Export streams all non-deleted tickets directly to the HTTP response as a downloadable
 * file. Import reads rows one by one using Apache Commons CSV; any row that fails
 * validation or persistence is counted as failed and its error message recorded, while
 * processing continues to the end of the file (partial-failure tolerance). A CREATE audit
 * entry is logged for each successfully imported ticket.
 */
@Service
@RequiredArgsConstructor
public class CsvService {

    private static final String[] HEADERS = {"id", "title", "description", "status", "priority", "type", "assigneeId"};

    private final TicketRepository ticketRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    public void exportToCsv(Long projectId, HttpServletResponse response) {
        findProjectOrThrow(projectId);
        List<Ticket> tickets = ticketRepository.findByProject_IdAndIsDeletedFalse(projectId);

        response.setContentType("text/csv");
        response.setHeader("Content-Disposition", "attachment; filename=\"tickets-" + projectId + ".csv\"");

        try (CSVPrinter printer = new CSVPrinter(response.getWriter(), CSVFormat.DEFAULT.builder().setHeader(HEADERS).build())) {
            for (Ticket ticket : tickets) {
                printer.printRecord(
                        ticket.getId(),
                        ticket.getTitle(),
                        ticket.getDescription(),
                        ticket.getStatus(),
                        ticket.getPriority(),
                        ticket.getType(),
                        ticket.getAssignee() != null ? ticket.getAssignee().getId() : ""
                );
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to write CSV: " + e.getMessage(), e);
        }
    }

    public ImportResultResponse importFromCsv(MultipartFile file, Long projectId) {
        Project project = findProjectOrThrow(projectId);

        int created = 0;
        int failed = 0;
        List<String> errors = new ArrayList<>();

        try (Reader reader = new InputStreamReader(file.getInputStream());
             CSVParser parser = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).build().parse(reader)) {

            int rowNum = 1;
            for (CSVRecord record : parser) {
                rowNum++;
                try {
                    String title = record.get("title");
                    if (title == null || title.isBlank()) {
                        throw new IllegalArgumentException("title is required");
                    }

                    TicketStatus status = TicketStatus.valueOf(record.get("status").trim().toUpperCase());
                    TicketPriority priority = TicketPriority.valueOf(record.get("priority").trim().toUpperCase());
                    TicketType type = TicketType.valueOf(record.get("type").trim().toUpperCase());

                    Ticket ticket = new Ticket();
                    ticket.setTitle(title.trim());
                    ticket.setDescription(record.get("description"));
                    ticket.setStatus(status);
                    ticket.setPriority(priority);
                    ticket.setType(type);
                    ticket.setProject(project);
                    ticket.setOverdue(false);

                    String assigneeIdStr = record.get("assigneeId");
                    if (assigneeIdStr != null && !assigneeIdStr.isBlank()) {
                        Long assigneeId = Long.parseLong(assigneeIdStr.trim());
                        userRepository.findById(assigneeId).ifPresent(ticket::setAssignee);
                    }

                    Ticket saved = ticketRepository.save(ticket);
                    auditLogService.log(AuditAction.CREATE, AuditEntityType.TICKET, saved.getId(),
                            SecurityUtils.getCurrentUserId(), AuditActor.USER);
                    created++;
                } catch (Exception e) {
                    failed++;
                    errors.add("Row " + rowNum + ": " + e.getMessage());
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to parse CSV: " + e.getMessage(), e);
        }

        return new ImportResultResponse(created, failed, errors);
    }

    private Project findProjectOrThrow(Long id) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + id));
        if (project.isDeleted()) throw new ResourceNotFoundException("Project not found with id: " + id);
        return project;
    }
}
