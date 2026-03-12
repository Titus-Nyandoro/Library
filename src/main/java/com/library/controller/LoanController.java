package com.library.controller;

import com.library.model.dto.response.LoanResponse;
import com.library.model.dto.response.PagedResponse;
import com.library.security.service.UserPrincipal;
import com.library.service.LoanService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * ═══════════════════════════════════════════════════════════════
 *  LOAN CONTROLLER
 * ═══════════════════════════════════════════════════════════════
 *
 *  Demonstrates resource ownership authorization:
 *  A STUDENT can only return their OWN loans.
 *  A TEACHER/ADMIN can see all active loans.
 *
 *  @AuthenticationPrincipal injects the resolved UserPrincipal —
 *  no token parsing, no repository call in the controller.
 *  Spring Security resolved this for us in the filter layer.
 */
@RestController
@RequestMapping("/api/v1/loans")
@RequiredArgsConstructor
@Tag(name = "Loans", description = "Book borrowing and returns")
@SecurityRequirement(name = "bearerAuth")
public class LoanController {

    private final LoanService loanService;

    @Operation(summary = "Borrow a book",
               description = "STUDENT and TEACHER can borrow. " +
                             "Cannot borrow the same book twice. Returns 201.")
    @PostMapping("/borrow/{bookId}")
    @PreAuthorize("hasAnyRole('ROLE_STUDENT', 'ROLE_TEACHER', 'ROLE_ADMIN')")
    public ResponseEntity<LoanResponse> borrowBook(
            @PathVariable Long bookId,
            @AuthenticationPrincipal UserPrincipal principal) {
        // Principal is injected from SecurityContext — never from request body
        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(loanService.borrowBook(bookId, principal.getId()));
    }

    @Operation(summary = "Return a borrowed book",
               description = "You can only return your OWN loans. " +
                             "Ownership is verified in the service layer.")
    @PutMapping("/return/{loanId}")
    @PreAuthorize("hasAnyRole('ROLE_STUDENT', 'ROLE_TEACHER', 'ROLE_ADMIN')")
    public ResponseEntity<LoanResponse> returnBook(
            @PathVariable Long loanId,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(loanService.returnBook(loanId, principal.getId()));
    }

    @Operation(summary = "Get my loan history",
               description = "Returns all loans (active and returned) for the authenticated user.")
    @GetMapping("/my")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<LoanResponse>> getMyLoans(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(loanService.getMyLoans(principal.getId()));
    }

    @Operation(summary = "Get all active loans (Admin/Teacher view)",
               description = "Paginated list of all currently borrowed books. " +
                             "ADMIN and TEACHER only.")
    @GetMapping("/active")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_TEACHER')")
    public ResponseEntity<PagedResponse<LoanResponse>> getAllActiveLoans(
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size) {

        Pageable pageable = PageRequest.of(page, Math.min(size, 100));
        return ResponseEntity.ok(loanService.getAllActiveLoans(pageable));
    }
}
