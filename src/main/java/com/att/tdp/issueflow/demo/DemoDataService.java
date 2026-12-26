package com.att.tdp.issueflow.demo;

import com.att.tdp.issueflow.entity.Comment;
import com.att.tdp.issueflow.entity.CommentMention;
import com.att.tdp.issueflow.entity.Project;
import com.att.tdp.issueflow.entity.Ticket;
import com.att.tdp.issueflow.entity.TicketDependency;
import com.att.tdp.issueflow.entity.User;
import com.att.tdp.issueflow.enums.AuditAction;
import com.att.tdp.issueflow.enums.AuditActor;
import com.att.tdp.issueflow.enums.AuditEntityType;
import com.att.tdp.issueflow.enums.TicketPriority;
import com.att.tdp.issueflow.enums.TicketStatus;
import com.att.tdp.issueflow.enums.TicketType;
import com.att.tdp.issueflow.enums.UserRole;
import com.att.tdp.issueflow.service.AuditLogService;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.hibernate.Session;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Fills the demo database with sample data at startup and restores it every hour.
 * Active only in the demo profile, and refuses to touch anything but the H2 demo database.
 */
@Service
@Profile("demo")
@RequiredArgsConstructor
public class DemoDataService {

    static final String DEMO_PASSWORD = "demo1234";

    // Children before parents, so foreign keys are never violated
    private static final List<String> TABLES = List.of("audit_logs", "comment_mentions", "comments",
            "attachments", "ticket_dependencies", "tickets", "projects", "users");

    private final EntityManager em;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;

    @EventListener(ApplicationReadyEvent.class)
    @Scheduled(cron = "${demo.reset-cron}")
    @Transactional
    public void reset() {
        requireH2();
        for (String table : TABLES) {
            em.createNativeQuery("DELETE FROM " + table).executeUpdate();
            // Stable ids keep already logged-in visitors logged in after a reset
            em.createNativeQuery("ALTER TABLE " + table + " ALTER COLUMN id RESTART WITH 1").executeUpdate();
        }
        em.clear();
        seed();
    }

    private void requireH2() {
        String db = em.unwrap(Session.class)
                .doReturningWork(c -> c.getMetaData().getDatabaseProductName());
        if (!"H2".equals(db)) {
            throw new IllegalStateException("Demo reset must only run on H2, but found " + db);
        }
    }

    private void seed() {
        LocalDateTime now = LocalDateTime.now();
        User admin = user("admin", "Alex Admin", UserRole.ADMIN);
        User dana = user("dana", "Dana Developer", UserRole.DEVELOPER);
        User sam = user("sam", "Sam Engineer", UserRole.DEVELOPER);

        Project shop = project("Online Shop", "Customer-facing store and checkout", admin);
        Project mobile = project("Mobile App", "iOS and Android client", admin);

        Ticket gateway = ticket(shop, "Integrate payment gateway", "Connect checkout to the payment provider's API.",
                TicketStatus.IN_PROGRESS, TicketPriority.HIGH, TicketType.FEATURE, dana, now.plusDays(3));
        Ticket launch = ticket(shop, "Launch new checkout page", "Blocked until the payment gateway is finished.",
                TicketStatus.IN_REVIEW, TicketPriority.MEDIUM, TicketType.FEATURE, sam, now.plusDays(7));
        ticket(shop, "Order emails arrive late", "Overdue on purpose: the scheduler raises its priority every minute.",
                TicketStatus.TODO, TicketPriority.LOW, TicketType.BUG, dana, now.minusHours(1));
        ticket(shop, "Add index to orders table", "Order history query is slow for large customers.",
                TicketStatus.TODO, TicketPriority.MEDIUM, TicketType.TECHNICAL, dana, null);
        ticket(shop, "Fix cart total rounding", "Totals were off by one cent with discounts.",
                TicketStatus.DONE, TicketPriority.HIGH, TicketType.BUG, sam, null);
        ticket(mobile, "Crash when opening settings", "Happens on first launch only.",
                TicketStatus.IN_PROGRESS, TicketPriority.CRITICAL, TicketType.BUG, sam, now.plusDays(1));
        ticket(mobile, "Dark mode", "Follow the system theme.",
                TicketStatus.TODO, TicketPriority.LOW, TicketType.FEATURE, dana, null);

        TicketDependency dependency = new TicketDependency();
        dependency.setTicket(launch);
        dependency.setBlocker(gateway);
        em.persist(dependency);

        Comment comment = new Comment();
        comment.setTicket(gateway);
        comment.setAuthor(sam);
        comment.setContent("@dana the sandbox keys are ready, you can start testing.");
        em.persist(comment);
        CommentMention mention = new CommentMention();
        mention.setComment(comment);
        mention.setUser(dana);
        em.persist(mention);
    }

    private User user(String username, String fullName, UserRole role) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(username + "@example.com");
        user.setFullName(fullName);
        user.setRole(role);
        user.setPassword(passwordEncoder.encode(DEMO_PASSWORD));
        em.persist(user);
        return user;
    }

    private Project project(String name, String description, User owner) {
        Project project = new Project();
        project.setName(name);
        project.setDescription(description);
        project.setOwner(owner);
        em.persist(project);
        auditLogService.log(AuditAction.CREATE, AuditEntityType.PROJECT, project.getId(), owner.getId(), AuditActor.USER);
        return project;
    }

    private Ticket ticket(Project project, String title, String description, TicketStatus status,
                          TicketPriority priority, TicketType type, User assignee, LocalDateTime dueDate) {
        Ticket ticket = new Ticket();
        ticket.setProject(project);
        ticket.setTitle(title);
        ticket.setDescription(description);
        ticket.setStatus(status);
        ticket.setPriority(priority);
        ticket.setType(type);
        ticket.setAssignee(assignee);
        ticket.setDueDate(dueDate);
        em.persist(ticket);
        auditLogService.log(AuditAction.CREATE, AuditEntityType.TICKET, ticket.getId(),
                project.getOwner().getId(), AuditActor.USER);
        return ticket;
    }
}
