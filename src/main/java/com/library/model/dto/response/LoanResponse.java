package com.library.model.dto.response;

import java.time.LocalDate;

public record LoanResponse(
    Long id,
    Long borrowerId,
    String borrowerName,
    Long bookId,
    String bookTitle,
    String bookIsbn,
    LocalDate borrowedAt,
    LocalDate dueDate,
    LocalDate returnedAt,
    boolean returned,
    boolean overdue
) {}
