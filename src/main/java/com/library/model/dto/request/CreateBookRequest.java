package com.library.model.dto.request;

import jakarta.validation.constraints.*;

public record CreateBookRequest(
    @NotBlank(message = "Title is required")
    @Size(max = 300, message = "Title must be under 300 characters")
    String title,

    @NotBlank(message = "Author is required")
    @Size(max = 200, message = "Author name too long")
    String author,

    @NotBlank(message = "ISBN is required")
    String isbn,

    @Size(max = 2000, message = "Description too long")
    String description,

    @NotBlank(message = "Genre is required")
    String genre,

    @NotNull(message = "Publish year is required")
    @Min(value = 1000, message = "Publish year invalid")
    @Max(value = 2100, message = "Publish year invalid")
    Integer publishYear,

    @NotNull(message = "Total copies required")
    @Min(value = 1, message = "Must have at least 1 copy")
    @Max(value = 1000, message = "Cannot add more than 1000 copies at once")
    Integer totalCopies
) {}
