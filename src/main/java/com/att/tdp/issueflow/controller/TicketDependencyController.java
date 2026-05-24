package com.att.tdp.issueflow.controller;

import com.att.tdp.issueflow.dto.dependency.AddDependencyRequest;
import com.att.tdp.issueflow.dto.dependency.DependencyResponse;
import com.att.tdp.issueflow.service.TicketDependencyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller for ticket blocker dependencies.
 *
 * Exposes endpoints to add and remove blocker relationships and to list all blockers
 * for a given ticket. The service enforces same-project and no-self-block constraints.
 */
@RestController
@RequestMapping("/tickets/{ticketId}/dependencies")
@RequiredArgsConstructor
public class TicketDependencyController {

    private final TicketDependencyService dependencyService;

    @PostMapping
    public void addDependency(@PathVariable Long ticketId,
                              @Valid @RequestBody AddDependencyRequest req) {
        dependencyService.addDependency(ticketId, req);
    }

    @GetMapping
    public List<DependencyResponse> getDependencies(@PathVariable Long ticketId) {
        return dependencyService.getDependencies(ticketId);
    }

    @DeleteMapping("/{blockerId}")
    public void removeDependency(@PathVariable Long ticketId,
                                 @PathVariable Long blockerId) {
        dependencyService.removeDependency(ticketId, blockerId);
    }
}
