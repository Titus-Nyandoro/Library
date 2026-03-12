package com.library.repository;

import com.library.model.entity.Book;
import com.library.model.enums.BookStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface BookRepository extends JpaRepository<Book, Long> {

    boolean existsByIsbn(String isbn);
    Optional<Book> findByIsbn(String isbn);

    // Paginated — never use findAll() without Pageable on tables that grow
    Page<Book> findAllByStatusNot(BookStatus status, Pageable pageable);

    Page<Book> findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCase(
        String title, String author, Pageable pageable);

    @Query("SELECT b FROM Book b WHERE b.availableCopies > 0 AND b.status != 'RETIRED'")
    Page<Book> findAvailableBooks(Pageable pageable);
}
