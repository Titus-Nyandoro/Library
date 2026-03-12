package com.library.service.impl;

import com.library.exception.BookNotFoundException;
import com.library.exception.DuplicateResourceException;
import com.library.model.dto.request.CreateBookRequest;
import com.library.model.dto.request.UpdateBookRequest;
import com.library.model.dto.response.BookResponse;
import com.library.model.dto.response.PagedResponse;
import com.library.model.entity.Book;
import com.library.model.enums.BookStatus;
import com.library.repository.BookRepository;
import com.library.service.BookService;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business logic only. No HTTP awareness. No security checks.
 * No try/catch — exceptions propagate to GlobalExceptionHandler.
 * Every write is @Transactional — partial saves are impossible.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class BookServiceImpl implements BookService {

    private final BookRepository bookRepository;

    @Override
    @Transactional
    @CircuitBreaker(name = "bookService")
    public BookResponse createBook(CreateBookRequest request) {
        // Guard: ISBN must be unique
        if (bookRepository.existsByIsbn(request.isbn())) {
            throw new DuplicateResourceException(
                "A book with ISBN " + request.isbn() + " already exists");
        }

        Book book = Book.builder()
            .title(request.title())
            .author(request.author())
            .isbn(request.isbn())
            .description(request.description())
            .genre(request.genre())
            .publishYear(request.publishYear())
            .totalCopies(request.totalCopies())
            .availableCopies(request.totalCopies())
            .status(BookStatus.AVAILABLE)
            .build();

        Book saved = bookRepository.save(book);
        log.info("Book created: isbn={} title={}", saved.getIsbn(), saved.getTitle());
        return toResponse(saved);
    }

    @Override
    @Transactional
    public BookResponse updateBook(Long id, UpdateBookRequest request) {
        Book book = findActiveBookById(id);

        // Patch semantics — only update non-null fields
        if (request.title()       != null) book.setTitle(request.title());
        if (request.author()      != null) book.setAuthor(request.author());
        if (request.description() != null) book.setDescription(request.description());
        if (request.genre()       != null) book.setGenre(request.genre());
        if (request.publishYear() != null) book.setPublishYear(request.publishYear());
        if (request.totalCopies() != null) {
            int delta = request.totalCopies() - book.getTotalCopies();
            book.setTotalCopies(request.totalCopies());
            book.setAvailableCopies(Math.max(0, book.getAvailableCopies() + delta));
        }

        return toResponse(bookRepository.save(book));
    }

    @Override
    @Transactional
    public void retireBook(Long id) {
        Book book = findActiveBookById(id);
        book.setStatus(BookStatus.RETIRED);
        bookRepository.save(book);
        log.info("Book retired: id={} isbn={}", id, book.getIsbn());
    }

    @Override
    @Transactional(readOnly = true)
    public BookResponse getBookById(Long id) {
        return toResponse(findActiveBookById(id));
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<BookResponse> getAllBooks(Pageable pageable) {
        return PagedResponse.from(
            bookRepository.findAllByStatusNot(BookStatus.RETIRED, pageable)
                          .map(this::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<BookResponse> searchBooks(String query, Pageable pageable) {
        return PagedResponse.from(
            bookRepository.findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCase(
                query, query, pageable).map(this::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<BookResponse> getAvailableBooks(Pageable pageable) {
        return PagedResponse.from(
            bookRepository.findAvailableBooks(pageable).map(this::toResponse));
    }

    // ── Private helpers ────────────────────────────────────────────────────

    private Book findActiveBookById(Long id) {
        Book book = bookRepository.findById(id)
            .orElseThrow(() -> new BookNotFoundException(id));
        if (book.getStatus() == BookStatus.RETIRED) {
            throw new BookNotFoundException(id);
        }
        return book;
    }

    private BookResponse toResponse(Book book) {
        return new BookResponse(
            book.getId(), book.getTitle(), book.getAuthor(), book.getIsbn(),
            book.getDescription(), book.getGenre(), book.getPublishYear(),
            book.getStatus(), book.getTotalCopies(), book.getAvailableCopies(),
            book.getCreatedBy(), book.getCreatedAt(), book.getUpdatedAt());
    }
}
