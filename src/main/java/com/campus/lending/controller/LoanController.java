package com.campus.lending.controller;

import com.campus.lending.dto.loan.CreateLoanRequestDTO;
import com.campus.lending.dto.loan.LoanResponseDTO;
import com.campus.lending.security.UserPrincipal;
import com.campus.lending.service.LoanService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/loans")
public class LoanController {

    private final LoanService loanService;

    public LoanController(LoanService loanService) {
        this.loanService = loanService;
    }

    @PostMapping
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<LoanResponseDTO> createLoanRequest(
            @Valid @RequestBody CreateLoanRequestDTO request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(loanService.createLoanRequest(request, principal));
    }

    @GetMapping
    public ResponseEntity<List<LoanResponseDTO>> getLoans(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(loanService.getLoans(principal));
    }

    @GetMapping("/{id}")
    public ResponseEntity<LoanResponseDTO> getLoanById(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(loanService.getLoanById(id, principal));
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasRole('STAFF')")
    public ResponseEntity<LoanResponseDTO> approveLoan(@PathVariable Long id) {
        return ResponseEntity.ok(loanService.approveLoan(id));
    }

    @PostMapping("/{id}/decline")
    @PreAuthorize("hasRole('STAFF')")
    public ResponseEntity<LoanResponseDTO> declineLoan(@PathVariable Long id) {
        return ResponseEntity.ok(loanService.declineLoan(id));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<LoanResponseDTO> cancelLoan(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(loanService.cancelLoan(id, principal));
    }

    @PostMapping("/{id}/pickup")
    @PreAuthorize("hasRole('STAFF')")
    public ResponseEntity<LoanResponseDTO> recordPickup(@PathVariable Long id) {
        return ResponseEntity.ok(loanService.recordPickup(id));
    }

    @PostMapping("/{id}/return")
    @PreAuthorize("hasRole('STAFF')")
    public ResponseEntity<LoanResponseDTO> recordReturn(@PathVariable Long id) {
        return ResponseEntity.ok(loanService.recordReturn(id));
    }
}
