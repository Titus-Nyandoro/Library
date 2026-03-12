package com.library.model.entity;

import com.library.model.enums.BookStatus;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
    name = "books",
    indexes = {
        @Index(name = "idx_book_isbn",   columnList = "isbn",   unique = true),
        @Index(name = "idx_book_status", columnList = "status"),
        @Index(name = "idx_book_author", columnList = "author")
    }
)
@Getter @Setter @Builder
@NoArgsConstructor @AllArgsConstructor
public class Book extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 300)
    private String title;

    @Column(nullable = false, length = 200)
    private String author;

    @Column(nullable = false, unique = true, length = 20)
    private String isbn;

    @Column(length = 2000)
    private String description;

    @Column(nullable = false)
    private String genre;

    @Column(nullable = false)
    private Integer publishYear;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private BookStatus status = BookStatus.AVAILABLE;

    @Column(nullable = false)
    @Builder.Default
    private Integer totalCopies = 1;

    @Column(nullable = false)
    @Builder.Default
    private Integer availableCopies = 1;
}
