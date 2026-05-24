package com.att.tdp.issueflow;

import com.att.tdp.issueflow.entity.Project;
import com.att.tdp.issueflow.entity.Ticket;
import com.att.tdp.issueflow.entity.User;
import com.att.tdp.issueflow.enums.TicketPriority;
import com.att.tdp.issueflow.enums.TicketStatus;
import com.att.tdp.issueflow.enums.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ProjectTest extends BaseIntegrationTest {

    @Test
    void createProjectReturnsCorrectFields() throws Exception {
        User admin = createUser("admin1", UserRole.ADMIN);

        mockMvc.perform(post("/projects")
                        .header("Authorization", bearer(admin.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"My Project","description":"desc","ownerId":%d}
                                """.formatted(admin.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("My Project"))
                .andExpect(jsonPath("$.ownerId").value(admin.getId()));
    }

    @Test
    void createProjectWithDuplicateNameReturns409() throws Exception {
        User admin = createUser("admin2", UserRole.ADMIN);
        createProject("taken", admin);

        mockMvc.perform(post("/projects")
                        .header("Authorization", bearer(admin.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"taken\",\"description\":\"d\",\"ownerId\":%d}".formatted(admin.getId())))
                .andExpect(status().isConflict());
    }

    @Test
    void getProjectByIdReturnsProject() throws Exception {
        User admin = createUser("admin3", UserRole.ADMIN);
        Project project = createProject("proj3", admin);

        mockMvc.perform(get("/projects/" + project.getId())
                        .header("Authorization", bearer(admin.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(project.getId()))
                .andExpect(jsonPath("$.name").value("proj3"));
    }

    @Test
    void updateProjectNameSucceeds() throws Exception {
        User admin = createUser("admin4", UserRole.ADMIN);
        Project project = createProject("old-name", admin);

        mockMvc.perform(patch("/projects/" + project.getId())
                        .header("Authorization", bearer(admin.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"new-name\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("new-name"));
    }

    @Test
    void adminCanGetDeletedProjects() throws Exception {
        User admin = createUser("admin5", UserRole.ADMIN);
        Project project = createProject("to-delete", admin);
        project.setDeleted(true);
        projectRepository.save(project);

        mockMvc.perform(get("/projects/deleted")
                        .header("Authorization", bearer(admin.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + project.getId() + ")]").exists());
    }

    @Test
    void nonAdminCannotGetDeletedProjectsReturns403() throws Exception {
        User dev = createUser("dev6", UserRole.DEVELOPER);

        mockMvc.perform(get("/projects/deleted")
                        .header("Authorization", bearer(dev.getId())))
                .andExpect(status().isForbidden());
    }

    @Test
    void workloadEndpointReturnsDevelopersSortedByLoad() throws Exception {
        User admin = createUser("admin7", UserRole.ADMIN);
        User dev1 = createUser("dev7a", UserRole.DEVELOPER);
        User dev2 = createUser("dev7b", UserRole.DEVELOPER);
        Project project = createProject("proj7", admin);

        Ticket t1 = createTicket(project, TicketStatus.IN_PROGRESS, TicketPriority.LOW);
        t1.setAssignee(dev1);
        ticketRepository.save(t1);

        mockMvc.perform(get("/projects/" + project.getId() + "/workload")
                        .header("Authorization", bearer(admin.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].userId").value(dev2.getId()))
                .andExpect(jsonPath("$[0].openTicketCount").value(0))
                .andExpect(jsonPath("$[1].userId").value(dev1.getId()))
                .andExpect(jsonPath("$[1].openTicketCount").value(1));
    }

    @Test
    void workloadExcludesNonDevelopers() throws Exception {
        User admin = createUser("admin8", UserRole.ADMIN);
        Project project = createProject("proj8", admin);

        mockMvc.perform(get("/projects/" + project.getId() + "/workload")
                        .header("Authorization", bearer(admin.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }
}
