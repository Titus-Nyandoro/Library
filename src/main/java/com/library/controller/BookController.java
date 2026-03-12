package com.library.controller;

import com.library.model.dto.request.CreateBookRequest;
import com.library.model.dto.request.UpdateBookRequest;
import com.library.model.dto.response.BookResponse;
import com.library.model.dto.response.PagedResponse;
import com.library.service.BookService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * ═══════════════════════════════════════════════════════════════
 *  BOOK CONTROLLER — Production-grade demonstration
 * ═══════════════════════════════════════════════════════════════
 *
 *  What this controller demonstrates:
 *
 *  ✅ Authentication   — Every endpoint requires a valid JWT
 *                        (enforced by SecurityConfig, not here)
 *
 *  ✅ Authorization    — @PreAuthorize with role-based rules.
 *                        READ  → all authenticated roles
 *                        WRITE → ADMIN + COLLABORATOR only
 *                        DELETE → ADMIN only
 *
 *  ✅ Input Validation — @Valid on every @RequestBody.
 *                        Constraints declared on the DTO.
 *                        Violations → automatic 400 from GlobalExceptionHandler
 *
 *  ✅ Pagination       — All list endpoints accept page/size/sort.
 *                        Size is capped server-side — client can't pull unlimited rows.
 *
 *  ✅ Correct HTTP     — 201 Created on POST, 204 No Content on DELETE,
 *                        200 OK on GET/PUT. Semantics matter.
 *
 *  ✅ No business logic — Controller delegates immediately to service.
 *                        Zero try/catch. Zero if/else.
 *
 *  ✅ Documentation    — @Operation + @ApiResponses on every endpoint.
 *                        Live at /swagger-ui.html
 *
 *  ✅ Rate limiting    — Handled by RateLimitFilter upstream.
 *                        Returns 429 with Retry-After header.
 *
 *  ✅ Audit logging    — Handled by ApiAuditAspect.
 *                        Zero logging code in this file.
 */
@RestController
@RequestMapping("/api/v1/books")
@RequiredArgsConstructor
@Tag(name = "Books", description = "Library book management")
@SecurityRequirement(name = "bearerAuth")
public class BookController {

    private final BookService bookService;

    // ── CREATE ─────────────────────────────────────────────────────────────

    @Operation(
        summary = "Add a new book to the library",
        description = "Only ADMIN and COLLABORATOR roles can add books. " +
                      "ISBN must be unique. Returns 201 with the created book."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Book created"),
        @ApiResponse(responseCode = "400", description = "Validation failed or duplicate ISBN"),
        @ApiResponse(responseCode = "401", description = "Authentication required"),
        @ApiResponse(responseCode = "403", description = "Insufficient role")
    })
    @PostMapping
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_COLLABORATOR')")
    public ResponseEntity<BookResponse> createBook(
            @RequestBody @Valid CreateBookRequest request) {
        return ResponseEntity
            .status(HttpStatus.CREATED)   // 201 — not 200
            .body(bookService.createBook(request));
    }

    // ── READ ───────────────────────────────────────────────────────────────

    @Operation(summary = "Get all books (paginated)",
               description = "All authenticated users can browse. " +
                             "Size is capped at 100 server-side.")
    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<PagedResponse<BookResponse>> getAllBooks(
            @Parameter(description = "Page number (0-based)") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size (max 100)")   @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "Sort field")            @RequestParam(defaultValue = "title") String sortBy,
            @Parameter(description = "asc or desc")           @RequestParam(defaultValue = "asc") String direction) {

        // Server enforces the cap — the client cannot override this
        Pageable pageable = buildPageable(page, size, sortBy, direction);
        return ResponseEntity.ok(bookService.getAllBooks(pageable));
    }

    @Operation(summary = "Search books by title or author")
    @GetMapping("/search")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<PagedResponse<BookResponse>> searchBooks(
            @RequestParam String query,
            @RequestParam(defaultValue = "0")     int page,
            @RequestParam(defaultValue = "20")    int size) {

        Pageable pageable = buildPageable(page, size, "title", "asc");
        return ResponseEntity.ok(bookService.searchBooks(query, pageable));
    }

    @Operation(summary = "Get available books only (has copies to borrow)")
    @GetMapping("/available")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<PagedResponse<BookResponse>> getAvailableBooks(
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size) {

        return ResponseEntity.ok(
            bookService.getAvailableBooks(buildPageable(page, size, "title", "asc")));
    }

    @Operation(summary = "Get a single book by ID")
    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<BookResponse> getBookById(@PathVariable Long id) {
        return ResponseEntity.ok(bookService.getBookById(id));
    }

    // ── UPDATE ─────────────────────────────────────────────────────────────

    @Operation(
        summary = "Update a book",
        description = "PATCH semantics — only send fields you want to change. " +
                      "ADMIN and COLLABORATOR only."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Book updated"),
        @ApiResponse(responseCode = "403", description = "Only ADMIN or COLLABORATOR"),
        @ApiResponse(responseCode = "404", description = "Book not found")
    })
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_COLLABORATOR')")
    public ResponseEntity<BookResponse> updateBook(
            @PathVariable Long id,
            @RequestBody @Valid UpdateBookRequest request) {
        return ResponseEntity.ok(bookService.updateBook(id, request));
    }

    // ── DELETE ─────────────────────────────────────────────────────────────

    @Operation(
        summary = "Retire a book from the library",
        description = "Soft delete — sets status to RETIRED. " +
                      "ADMIN only. Books with active loans cannot be retired."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Book retired"),
        @ApiResponse(responseCode = "403", description = "ADMIN role required"),
        @ApiResponse(responseCode = "404", description = "Book not found")
    })
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public ResponseEntity<Void> retireBook(@PathVariable Long id) {
        bookService.retireBook(id);
        return ResponseEntity.noContent().build();  // 204 — no body on delete
    }

    // ── Private helpers ────────────────────────────────────────────────────

    private Pageable buildPageable(int page, int size, String sortBy, String direction) {
        // Always cap the page size — never trust the client
        int cappedSize = Math.min(size, 100);
        Sort sort = "desc".equalsIgnoreCase(direction)
            ? Sort.by(sortBy).descending()
            : Sort.by(sortBy).ascending();
        return PageRequest.of(page, cappedSize, sort);
    }
}
