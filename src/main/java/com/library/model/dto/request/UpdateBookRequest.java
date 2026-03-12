package com.library.model.dto.request;

import jakarta.validation.constraints.*;

public record UpdateBookRequest(
    @Size(max = 300) String title,
    @Size(max = 200) String author,
    @Size(max = 2000) String description,
    String genre,
    @Min(1000) @Max(2100) Integer publishYear,
    @Min(1) @Max(1000) Integer totalCopies
) {}
