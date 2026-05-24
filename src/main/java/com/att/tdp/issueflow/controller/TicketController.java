package com.att.tdp.issueflow.controller;

import com.att.tdp.issueflow.dto.csv.ImportResultResponse;
import com.att.tdp.issueflow.dto.ticket.CreateTicketRequest;
import com.att.tdp.issueflow.dto.ticket.TicketResponse;
import com.att.tdp.issueflow.dto.ticket.UpdateTicketRequest;
import com.att.tdp.issueflow.service.CsvService;
import com.att.tdp.issueflow.service.TicketService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * REST controller for ticket lifecycle and CSV bulk operations.
 *
 * Exposes CRUD endpoints under /tickets, soft-delete and restore (ADMIN),
 * and CSV export/import for bulk ticket management within a project.
 */
@RestController
@RequestMapping("/tickets")
@RequiredArgsConstructor
public class TicketController {

    private final TicketService ticketService;
    private final CsvService csvService;

    @GetMapping
    public List<TicketResponse> getAllByProject(@RequestParam Long projectId) {
        return ticketService.getAllByProject(projectId);
    }

    @GetMapping("/export")
    public void exportToCsv(@RequestParam Long projectId, HttpServletResponse response) {
        csvService.exportToCsv(projectId, response);
    }

    @GetMapping("/deleted")
    public List<TicketResponse> getDeleted(@RequestParam Long projectId) {
        return ticketService.getDeleted(projectId);
    }

    @GetMapping("/{ticketId}")
    public TicketResponse getById(@PathVariable Long ticketId) {
        return ticketService.getById(ticketId);
    }

    @PostMapping
    public TicketResponse create(@Valid @RequestBody CreateTicketRequest request) {
        return ticketService.create(request);
    }

    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ImportResultResponse importFromCsv(@RequestParam("file") MultipartFile file,
                                              @RequestParam("projectId") Long projectId) {
        return csvService.importFromCsv(file, projectId);
    }

    @PatchMapping("/{ticketId}")
    public TicketResponse update(@PathVariable Long ticketId, @RequestBody UpdateTicketRequest request) {
        return ticketService.update(ticketId, request);
    }

    @DeleteMapping("/{ticketId}")
    public void delete(@PathVariable Long ticketId) {
        ticketService.delete(ticketId);
    }

    @PostMapping("/{ticketId}/restore")
    public void restore(@PathVariable Long ticketId) {
        ticketService.restore(ticketId);
    }
}
