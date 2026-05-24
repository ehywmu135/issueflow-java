package com.att.tdp.issueflow.entity;

import com.att.tdp.issueflow.enums.UserRole;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Persistent user account.
 *
 * Roles determine what actions are permitted: ADMIN can access soft-deleted records and
 * restore them; DEVELOPER is the candidate pool for auto-assignment. The {@code createdAt}
 * timestamp is immutable after first save and acts as the tie-breaker for auto-assignment
 * (oldest user wins when ticket load is equal).
 */
@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String username;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String fullName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserRole role;

    @Column(nullable = true)
    private String password;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    private void prePersist() {
        this.createdAt = LocalDateTime.now();
    }
}
