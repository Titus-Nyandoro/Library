package com.library.model.entity;

import com.library.model.enums.Role;
import jakarta.persistence.*;
import lombok.*;

import java.util.Set;

@Entity
@Table(
    name = "users",
    indexes = {
        @Index(name = "idx_user_email", columnList = "email", unique = true)
    }
)
@Getter @Setter @Builder
@NoArgsConstructor @AllArgsConstructor
public class User extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    @Column(nullable = false, length = 100)
    private String fullName;

    /**
     * Stored as an @ElementCollection so each role
     * gets its own row in user_roles table.
     * A user CAN have multiple roles (e.g. TEACHER + COLLABORATOR).
     */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_roles",
        joinColumns = @JoinColumn(name = "user_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "role")
    private Set<Role> roles;

    @Column(nullable = false)
    @Builder.Default
    private boolean enabled = true;

    // Loans are loaded lazily — never eagerly load collections
    // that you don't always need
    @OneToMany(mappedBy = "borrower", fetch = FetchType.LAZY,
               cascade = CascadeType.ALL)
    private Set<Loan> loans;
}
