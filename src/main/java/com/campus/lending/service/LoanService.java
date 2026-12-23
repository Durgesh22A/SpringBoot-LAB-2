package com.campus.lending.service;

import com.campus.lending.dto.loan.CreateLoanRequestDTO;
import com.campus.lending.dto.loan.LoanResponseDTO;
import com.campus.lending.security.UserPrincipal;

import java.util.List;

public interface LoanService {
    LoanResponseDTO createLoanRequest(CreateLoanRequestDTO requestDTO, UserPrincipal principal);
    List<LoanResponseDTO> getLoans(UserPrincipal principal);
    LoanResponseDTO getLoanById(Long loanId, UserPrincipal principal);
    LoanResponseDTO approveLoan(Long loanId);
    LoanResponseDTO declineLoan(Long loanId);
    LoanResponseDTO cancelLoan(Long loanId, UserPrincipal principal);
    LoanResponseDTO recordPickup(Long loanId);
    LoanResponseDTO recordReturn(Long loanId);
}
