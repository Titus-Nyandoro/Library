package com.library.model.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

/**
 * Immutable audit trail. Every destructive or sensitive operation
 * writes a record here. No updates, no deletes ever touch this table.
 */
@Entity
@Table(
    name = "audit_logs",
    indexes = {
        @Index(name = "idx_audit_user",   columnList = "user_id"),
        @Index(name = "idx_audit_action", columnList = "action"),
        @Index(name = "idx_audit_ts",     columnList = "timestamp")
    }
)
@Getter @Builder
@NoArgsConstructor @AllArgsConstructor
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;
    private String userEmail;

    @Column(nullable = false)
    private String action;         // "BOOK_CREATED", "BOOK_DELETED", "BOOK_BORROWED"

    private String resourceType;   // "BOOK", "USER", "LOAN"
    private String resourceId;

    @Column(nullable = false)
    private String ipAddress;

    private String userAgent;
    private String httpMethod;
    private String requestUri;

    @Column(nullable = false)
    private String result;         // "SUCCESS" | "FAILURE"

    @Column(length = 2000)
    private String details;        // JSON blob for extra context

    private Long durationMs;

    @Column(nullable = false)
    private LocalDateTime timestamp;
}
