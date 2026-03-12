package com.library.service;

import com.library.model.dto.response.LoanResponse;
import com.library.model.dto.response.PagedResponse;
import org.springframework.data.domain.Pageable;
import java.util.List;

public interface LoanService {
    LoanResponse borrowBook(Long bookId, Long borrowerId);
    LoanResponse returnBook(Long loanId, Long borrowerId);
    List<LoanResponse> getMyLoans(Long userId);
    PagedResponse<LoanResponse> getAllActiveLoans(Pageable pageable);
}
