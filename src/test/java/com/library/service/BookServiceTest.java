package com.library.service;

import com.library.exception.BookNotFoundException;
import com.library.exception.DuplicateResourceException;
import com.library.model.dto.request.CreateBookRequest;
import com.library.model.dto.response.BookResponse;
import com.library.model.entity.Book;
import com.library.model.enums.BookStatus;
import com.library.repository.BookRepository;
import com.library.service.impl.BookServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.*;

/**
 * Unit tests for BookService.
 * Mocked repository — zero Spring context, fast execution.
 * Tests business logic in complete isolation.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("BookService")
class BookServiceTest {

    @Mock  BookRepository bookRepository;
    @InjectMocks BookServiceImpl bookService;

    private CreateBookRequest validRequest;
    private Book savedBook;

    @BeforeEach
    void setUp() {
        validRequest = new CreateBookRequest(
            "Clean Code", "Robert C. Martin", "978-0132350884",
            "A handbook of agile software craftsmanship.",
            "Software Engineering", 2008, 3);

        savedBook = Book.builder()
            .id(1L).title("Clean Code").author("Robert C. Martin")
            .isbn("978-0132350884").genre("Software Engineering")
            .publishYear(2008).totalCopies(3).availableCopies(3)
            .status(BookStatus.AVAILABLE).build();
    }

    @Nested
    @DisplayName("createBook")
    class CreateBook {

        @Test
        @DisplayName("returns BookResponse when ISBN is unique")
        void succeeds_whenIsbnIsUnique() {
            given(bookRepository.existsByIsbn("978-0132350884")).willReturn(false);
            given(bookRepository.save(any(Book.class))).willReturn(savedBook);

            BookResponse result = bookService.createBook(validRequest);

            assertThat(result.title()).isEqualTo("Clean Code");
            assertThat(result.availableCopies()).isEqualTo(3);
            assertThat(result.status()).isEqualTo(BookStatus.AVAILABLE);
            then(bookRepository).should().save(any(Book.class));
        }

        @Test
        @DisplayName("throws DuplicateResourceException when ISBN already exists")
        void throws_whenIsbnDuplicate() {
            given(bookRepository.existsByIsbn("978-0132350884")).willReturn(true);

            assertThatThrownBy(() -> bookService.createBook(validRequest))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("978-0132350884");

            then(bookRepository).should(never()).save(any());
        }
    }

    @Nested
    @DisplayName("getBookById")
    class GetBookById {

        @Test
        @DisplayName("returns book when found and not retired")
        void succeeds_whenBookExists() {
            given(bookRepository.findById(1L)).willReturn(Optional.of(savedBook));

            BookResponse result = bookService.getBookById(1L);

            assertThat(result.id()).isEqualTo(1L);
            assertThat(result.isbn()).isEqualTo("978-0132350884");
        }

        @Test
        @DisplayName("throws BookNotFoundException when book does not exist")
        void throws_whenBookNotFound() {
            given(bookRepository.findById(99L)).willReturn(Optional.empty());

            assertThatThrownBy(() -> bookService.getBookById(99L))
                .isInstanceOf(BookNotFoundException.class)
                .hasMessageContaining("99");
        }

        @Test
        @DisplayName("throws BookNotFoundException for retired books")
        void throws_whenBookIsRetired() {
            Book retired = Book.builder().id(1L).status(BookStatus.RETIRED)
                .isbn("123").title("Old Book").author("A").genre("X")
                .publishYear(2000).totalCopies(1).availableCopies(0).build();
            given(bookRepository.findById(1L)).willReturn(Optional.of(retired));

            assertThatThrownBy(() -> bookService.getBookById(1L))
                .isInstanceOf(BookNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("retireBook")
    class RetireBook {

        @Test
        @DisplayName("sets book status to RETIRED")
        void setsStatusToRetired() {
            given(bookRepository.findById(1L)).willReturn(Optional.of(savedBook));
            given(bookRepository.save(any())).willReturn(savedBook);

            bookService.retireBook(1L);

            assertThat(savedBook.getStatus()).isEqualTo(BookStatus.RETIRED);
            then(bookRepository).should().save(savedBook);
        }
    }
}
