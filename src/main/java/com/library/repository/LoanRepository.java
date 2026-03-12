package com.library.repository;

import com.library.model.entity.Loan;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface LoanRepository extends JpaRepository<Loan, Long> {

    // N+1 prevention: JOIN FETCH both associations in one query
    @Query("""
        SELECT l FROM Loan l
        JOIN FETCH l.borrower
        JOIN FETCH l.book
        WHERE l.borrower.id = :userId
        """)
    List<Loan> findAllByBorrowerIdWithDetails(Long userId);

    @Query("""
        SELECT l FROM Loan l
        JOIN FETCH l.borrower
        JOIN FETCH l.book
        WHERE l.returned = false
        """)
    Page<Loan> findAllActiveLoansWithDetails(Pageable pageable);

    Optional<Loan> findByBorrowerIdAndBookIdAndReturnedFalse(Long borrowerId, Long bookId);

    boolean existsByBorrowerIdAndBookIdAndReturnedFalse(Long borrowerId, Long bookId);

    @Query("SELECT l FROM Loan l WHERE l.returned = false AND l.dueDate < :today")
    List<Loan> findOverdueLoans(LocalDate today);
}
