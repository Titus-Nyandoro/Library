package com.library.model.dto.response;

import com.library.model.enums.BookStatus;
import java.time.LocalDateTime;

public record BookResponse(
    Long id,
    String title,
    String author,
    String isbn,
    String description,
    String genre,
    Integer publishYear,
    BookStatus status,
    Integer totalCopies,
    Integer availableCopies,
    String createdBy,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {}
