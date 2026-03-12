package com.library.service;

import com.library.model.dto.request.CreateBookRequest;
import com.library.model.dto.request.UpdateBookRequest;
import com.library.model.dto.response.BookResponse;
import com.library.model.dto.response.PagedResponse;
import org.springframework.data.domain.Pageable;

public interface BookService {
    BookResponse createBook(CreateBookRequest request);
    BookResponse updateBook(Long id, UpdateBookRequest request);
    void retireBook(Long id);
    BookResponse getBookById(Long id);
    PagedResponse<BookResponse> getAllBooks(Pageable pageable);
    PagedResponse<BookResponse> searchBooks(String query, Pageable pageable);
    PagedResponse<BookResponse> getAvailableBooks(Pageable pageable);
}
