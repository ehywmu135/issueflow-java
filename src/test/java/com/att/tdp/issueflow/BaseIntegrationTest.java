package com.att.tdp.issueflow;

import com.att.tdp.issueflow.entity.Project;
import com.att.tdp.issueflow.entity.Ticket;
import com.att.tdp.issueflow.entity.User;
import com.att.tdp.issueflow.enums.TicketPriority;
import com.att.tdp.issueflow.enums.TicketStatus;
import com.att.tdp.issueflow.enums.TicketType;
import com.att.tdp.issueflow.enums.UserRole;
import com.att.tdp.issueflow.repository.AttachmentRepository;
import com.att.tdp.issueflow.repository.AuditLogRepository;
import com.att.tdp.issueflow.repository.CommentMentionRepository;
import com.att.tdp.issueflow.repository.CommentRepository;
import com.att.tdp.issueflow.repository.ProjectRepository;
import com.att.tdp.issueflow.repository.TicketDependencyRepository;
import com.att.tdp.issueflow.repository.TicketRepository;
import com.att.tdp.issueflow.repository.UserRepository;
import com.att.tdp.issueflow.security.JwtUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
public abstract class BaseIntegrationTest {

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected JwtUtil jwtUtil;

    @Autowired
    protected ObjectMapper objectMapper;

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected ProjectRepository projectRepository;

    @Autowired
    protected TicketRepository ticketRepository;

    @Autowired
    protected AuditLogRepository auditLogRepository;

    @Autowired
    protected CommentRepository commentRepository;

    @Autowired
    protected CommentMentionRepository commentMentionRepository;

    @Autowired
    protected TicketDependencyRepository ticketDependencyRepository;

    @Autowired
    protected AttachmentRepository attachmentRepository;

    @Autowired
    protected PasswordEncoder passwordEncoder;

    @BeforeEach
    void cleanDatabase() {
        auditLogRepository.deleteAll();
        commentMentionRepository.deleteAll();
        commentRepository.deleteAll();
        attachmentRepository.deleteAll();
        ticketDependencyRepository.deleteAll();
        ticketRepository.deleteAll();
        projectRepository.deleteAll();
        userRepository.deleteAll();
    }

    protected User createUser(String username, UserRole role) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(username + "@test.com");
        user.setFullName(username + " User");
        user.setRole(role);
        user.setPassword(passwordEncoder.encode("password"));
        return userRepository.save(user);
    }

    protected Project createProject(String name, User owner) {
        Project project = new Project();
        project.setName(name);
        project.setDescription("Test project");
        project.setOwner(owner);
        return projectRepository.save(project);
    }

    protected Ticket createTicket(Project project, TicketStatus status, TicketPriority priority) {
        Ticket ticket = new Ticket();
        ticket.setTitle("Test Ticket");
        ticket.setStatus(status);
        ticket.setPriority(priority);
        ticket.setType(TicketType.BUG);
        ticket.setProject(project);
        ticket.setOverdue(false);
        return ticketRepository.save(ticket);
    }

    protected String token(Long userId) {
        return jwtUtil.generateToken(userId);
    }

    protected String bearer(Long userId) {
        return "Bearer " + token(userId);
    }
}
