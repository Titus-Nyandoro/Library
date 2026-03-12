package com.library.service.impl;

import com.library.exception.*;
import com.library.model.dto.response.LoanResponse;
import com.library.model.dto.response.PagedResponse;
import com.library.model.entity.Book;
import com.library.model.entity.Loan;
import com.library.model.entity.User;
import com.library.model.enums.BookStatus;
import com.library.repository.BookRepository;
import com.library.repository.LoanRepository;
import com.library.repository.UserRepository;
import com.library.service.LoanService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class LoanServiceImpl implements LoanService {

    private final LoanRepository loanRepository;
    private final BookRepository bookRepository;
    private final UserRepository userRepository;

    private static final int LOAN_DURATION_DAYS = 14;

    @Override
    @Transactional   // Atomic: book update + loan creation both succeed or both fail
    public LoanResponse borrowBook(Long bookId, Long borrowerId) {
        Book book = bookRepository.findById(bookId)
            .orElseThrow(() -> new BookNotFoundException(bookId));

        User borrower = userRepository.findById(borrowerId)
            .orElseThrow(() -> new UserNotFoundException(borrowerId));

        // Business rule: can't borrow the same book twice
        if (loanRepository.existsByBorrowerIdAndBookIdAndReturnedFalse(borrowerId, bookId)) {
            throw new ActiveLoanException(
                "You already have an active loan for: " + book.getTitle());
        }

        if (book.getAvailableCopies() <= 0 || book.getStatus() != BookStatus.AVAILABLE) {
            throw new BookNotAvailableException(book.getTitle());
        }

        // Decrement available copies
        book.setAvailableCopies(book.getAvailableCopies() - 1);
        if (book.getAvailableCopies() == 0) {
            book.setStatus(BookStatus.BORROWED);
        }
        bookRepository.save(book);

        Loan loan = Loan.builder()
            .borrower(borrower)
            .book(book)
            .borrowedAt(LocalDate.now())
            .dueDate(LocalDate.now().plusDays(LOAN_DURATION_DAYS))
            .returned(false)
            .build();

        Loan saved = loanRepository.save(loan);
        log.info("Book borrowed: userId={} bookId={} dueDate={}", borrowerId, bookId, saved.getDueDate());
        return toResponse(saved);
    }

    @Override
    @Transactional
    public LoanResponse returnBook(Long loanId, Long borrowerId) {
        Loan loan = loanRepository.findById(loanId)
            .orElseThrow(() -> new ActiveLoanException("Loan not found: " + loanId));

        // Ownership check: you can only return your own book
        if (!loan.getBorrower().getId().equals(borrowerId)) {
            throw new ActiveLoanException("This loan does not belong to you");
        }

        if (loan.isReturned()) {
            throw new ActiveLoanException("This book has already been returned");
        }

        loan.setReturned(true);
        loan.setReturnedAt(LocalDate.now());

        // Restore availability
        Book book = loan.getBook();
        book.setAvailableCopies(book.getAvailableCopies() + 1);
        if (book.getStatus() == BookStatus.BORROWED) {
            book.setStatus(BookStatus.AVAILABLE);
        }
        bookRepository.save(book);

        Loan saved = loanRepository.save(loan);
        log.info("Book returned: userId={} bookId={} loanId={}", borrowerId, book.getId(), loanId);
        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LoanResponse> getMyLoans(Long userId) {
        // JOIN FETCH — loads borrower and book in ONE query, not N+1
        return loanRepository.findAllByBorrowerIdWithDetails(userId)
            .stream()
            .map(this::toResponse)
            .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<LoanResponse> getAllActiveLoans(Pageable pageable) {
        return PagedResponse.from(
            loanRepository.findAllActiveLoansWithDetails(pageable)
                          .map(this::toResponse));
    }

    private LoanResponse toResponse(Loan loan) {
        boolean overdue = !loan.isReturned() && LocalDate.now().isAfter(loan.getDueDate());
        return new LoanResponse(
            loan.getId(),
            loan.getBorrower().getId(),
            loan.getBorrower().getFullName(),
            loan.getBook().getId(),
            loan.getBook().getTitle(),
            loan.getBook().getIsbn(),
            loan.getBorrowedAt(),
            loan.getDueDate(),
            loan.getReturnedAt(),
            loan.isReturned(),
            overdue
        );
    }
}
