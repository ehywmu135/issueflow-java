package com.att.tdp.issueflow.service;

import com.att.tdp.issueflow.dto.project.CreateProjectRequest;
import com.att.tdp.issueflow.dto.project.ProjectResponse;
import com.att.tdp.issueflow.dto.project.UpdateProjectRequest;
import com.att.tdp.issueflow.dto.project.WorkloadResponse;
import com.att.tdp.issueflow.entity.Project;
import com.att.tdp.issueflow.entity.User;
import com.att.tdp.issueflow.enums.AuditAction;
import com.att.tdp.issueflow.enums.TicketStatus;
import com.att.tdp.issueflow.enums.AuditActor;
import com.att.tdp.issueflow.enums.AuditEntityType;
import com.att.tdp.issueflow.enums.UserRole;
import com.att.tdp.issueflow.exception.BadRequestException;
import com.att.tdp.issueflow.exception.ConflictException;
import com.att.tdp.issueflow.exception.ForbiddenException;
import com.att.tdp.issueflow.exception.ResourceNotFoundException;
import com.att.tdp.issueflow.repository.ProjectRepository;
import com.att.tdp.issueflow.repository.TicketRepository;
import com.att.tdp.issueflow.repository.UserRepository;
import com.att.tdp.issueflow.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final TicketRepository ticketRepository;
    private final AuditLogService auditLogService;

    public List<ProjectResponse> getAllProjects() {
        return projectRepository.findByIsDeletedFalse().stream()
                .map(ProjectResponse::from)
                .toList();
    }

    public ProjectResponse getProjectById(Long id) {
        return ProjectResponse.from(findProjectOrThrow(id));
    }

    public ProjectResponse createProject(CreateProjectRequest req) {
        if (projectRepository.existsByName(req.getName())) {
            throw new ConflictException("Project name '" + req.getName() + "' is already taken");
        }

        User owner = findUserOrThrow(req.getOwnerId());

        Project project = new Project();
        project.setName(req.getName());
        project.setDescription(req.getDescription());
        project.setOwner(owner);

        Project saved = projectRepository.save(project);
        auditLogService.log(AuditAction.CREATE, AuditEntityType.PROJECT, saved.getId(), SecurityUtils.getCurrentUserId(), AuditActor.USER);
        return ProjectResponse.from(saved);
    }

    public ProjectResponse updateProject(Long id, UpdateProjectRequest req) {
        Project project = findProjectOrThrow(id);

        if (req.getName() != null) {
            if (!req.getName().equals(project.getName()) && projectRepository.existsByName(req.getName())) {
                throw new ConflictException("Project name '" + req.getName() + "' is already taken");
            }
            project.setName(req.getName());
        }
        if (req.getDescription() != null) {
            project.setDescription(req.getDescription());
        }
        if (req.getOwnerId() != null) {
            project.setOwner(findUserOrThrow(req.getOwnerId()));
        }

        Project saved = projectRepository.save(project);
        auditLogService.log(AuditAction.UPDATE, AuditEntityType.PROJECT, id, SecurityUtils.getCurrentUserId(), AuditActor.USER);
        return ProjectResponse.from(saved);
    }

    public void deleteProject(Long id) {
        Project project = findProjectOrThrow(id);
        project.setDeleted(true);
        projectRepository.save(project);
        auditLogService.log(AuditAction.DELETE, AuditEntityType.PROJECT, id, SecurityUtils.getCurrentUserId(), AuditActor.USER);
    }

    public List<ProjectResponse> getDeletedProjects() {
        requireAdmin();
        return projectRepository.findByIsDeletedTrue().stream()
                .map(ProjectResponse::from)
                .toList();
    }

    public void restoreProject(Long id) {
        requireAdmin();
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + id));
        if (!project.isDeleted()) {
            throw new BadRequestException("Project is not deleted");
        }
        project.setDeleted(false);
        projectRepository.save(project);
        auditLogService.log(AuditAction.RESTORE, AuditEntityType.PROJECT, id, SecurityUtils.getCurrentUserId(), AuditActor.USER);
    }

    public List<WorkloadResponse> getWorkload(Long projectId) {
        findProjectOrThrow(projectId);
        return userRepository.findAll().stream()
                .filter(u -> u.getRole() == UserRole.DEVELOPER)
                .map(u -> new WorkloadResponse(
                        u.getId(),
                        u.getUsername(),
                        ticketRepository.countByAssignee_IdAndProject_IdAndStatusNotAndIsDeletedFalse(
                                u.getId(), projectId, TicketStatus.DONE)))
                .sorted(java.util.Comparator.comparingLong(WorkloadResponse::getOpenTicketCount))
                .toList();
    }

    private void requireAdmin() {
        User user = userRepository.findById(SecurityUtils.getCurrentUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (user.getRole() != UserRole.ADMIN) {
            throw new ForbiddenException("This action requires ADMIN role");
        }
    }

    private Project findProjectOrThrow(Long id) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + id));
        if (project.isDeleted()) throw new ResourceNotFoundException("Project not found with id: " + id);
        return project;
    }

    private User findUserOrThrow(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }
}
