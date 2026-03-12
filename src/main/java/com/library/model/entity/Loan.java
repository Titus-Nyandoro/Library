package com.library.model.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;

/**
 * Represents a book borrow event.
 * One loan = one student borrowing one book copy.
 */
@Entity
@Table(
    name = "loans",
    indexes = {
        @Index(name = "idx_loan_borrower", columnList = "borrower_id"),
        @Index(name = "idx_loan_book",     columnList = "book_id"),
        @Index(name = "idx_loan_returned", columnList = "returned")
    }
)
@Getter @Setter @Builder
@NoArgsConstructor @AllArgsConstructor
public class Loan extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "borrower_id", nullable = false)
    private User borrower;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "book_id", nullable = false)
    private Book book;

    @Column(nullable = false)
    private LocalDate borrowedAt;

    @Column(nullable = false)
    private LocalDate dueDate;

    private LocalDate returnedAt;

    @Column(nullable = false)
    @Builder.Default
    private boolean returned = false;
}
