package com.campus.lending.service.Impl;

import com.campus.lending.dto.loan.CreateLoanRequestDTO;
import com.campus.lending.dto.loan.LoanResponseDTO;
import com.campus.lending.exception.ConflictException;
import com.campus.lending.exception.ForbiddenException;
import com.campus.lending.exception.ResourceNotFoundException;
import com.campus.lending.model.*;
import com.campus.lending.repository.EquipmentItemRepository;
import com.campus.lending.repository.LoanRequestRepository;
import com.campus.lending.repository.UserRepository;
import com.campus.lending.security.UserPrincipal;
import com.campus.lending.service.LoanService;
import com.campus.lending.service.NotificationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;

@Service
@Transactional
public class LoanServiceImpl implements LoanService {

    private static final EnumSet<LoanStatus> BLOCKING_STATUSES =
            EnumSet.of(LoanStatus.APPROVED, LoanStatus.CHECKED_OUT);

    private final LoanRequestRepository loanRequestRepository;
    private final EquipmentItemRepository equipmentItemRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public LoanServiceImpl(LoanRequestRepository loanRequestRepository,
                           EquipmentItemRepository equipmentItemRepository,
                           UserRepository userRepository,
                           NotificationService notificationService) {
        this.loanRequestRepository = loanRequestRepository;
        this.equipmentItemRepository = equipmentItemRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    @Override
    public LoanResponseDTO createLoanRequest(CreateLoanRequestDTO requestDTO, UserPrincipal principal) {
        if (requestDTO.getEndDate().isBefore(requestDTO.getStartDate())) {
            throw new IllegalArgumentException("endDate cannot be before startDate");
        }
        EquipmentItem item = equipmentItemRepository.findDetailedById(requestDTO.getItemId())
                .orElseThrow(() -> new ResourceNotFoundException("Equipment item not found with id: " + requestDTO.getItemId()));
        if (item.isRetired()) {
            throw new ConflictException("Retired equipment cannot accept new loan requests");
        }
        User student = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Student account not found"));

        // Pending requests do not reserve inventory
        LoanRequest saved = loanRequestRepository.save(
                new LoanRequest(student, item, requestDTO.getStartDate(), requestDTO.getEndDate())
        );
        return LoanResponseDTO.from(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LoanResponseDTO> getLoans(UserPrincipal principal) {
        List<LoanRequest> loans = principal.getRole() == Role.STAFF
                ? loanRequestRepository.findAllDetailed()
                : loanRequestRepository.findByStudentId(principal.getId());
        return loans.stream().map(LoanResponseDTO::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public LoanResponseDTO getLoanById(Long loanId, UserPrincipal principal) {
        LoanRequest loan = loanRequestRepository.findDetailedById(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan request not found with id: " + loanId));
        if (principal.getRole() != Role.STAFF && !loan.getStudent().getId().equals(principal.getId())) {
            throw new ForbiddenException("You do not have permission to view this loan request");
        }
        return LoanResponseDTO.from(loan);
    }

    @Override
    public LoanResponseDTO approveLoan(Long loanId) {
        Long itemId = loanRequestRepository.findItemIdById(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan request not found with id: " + loanId));

        // Acquire pessimistic write lock on the physical item row to serialize overlapping approvals atomically
        EquipmentItem lockedItem = equipmentItemRepository.findByIdForUpdate(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Equipment item not found with id: " + itemId));
        if (lockedItem.isRetired()) {
            throw new ConflictException("Cannot approve loan for retired equipment");
        }

        LoanRequest loan = loanRequestRepository.findDetailedById(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan request not found with id: " + loanId));
        if (loan.getStatus() != LoanStatus.PENDING) {
            throw new ConflictException("Only PENDING requests can be approved; current status: " + loan.getStatus());
        }

        boolean overlaps = loanRequestRepository.existsOverlappingLoan(
                lockedItem.getId(),
                loan.getId(),
                BLOCKING_STATUSES,
                loan.getStartDate(),
                loan.getEndDate()
        );
        if (overlaps) {
            throw new ConflictException("Equipment is already reserved for overlapping dates");
        }

        loan.setStatus(LoanStatus.APPROVED);
        LoanRequest saved = loanRequestRepository.save(loan);

        notificationService.createDecisionNotification(
                saved.getStudent(),
                saved.getId(),
                "Your loan request #" + saved.getId() + " for " + lockedItem.getName()
                        + " (" + saved.getStartDate() + " to " + saved.getEndDate() + ") was APPROVED."
        );
        return LoanResponseDTO.from(saved);
    }

    @Override
    public LoanResponseDTO declineLoan(Long loanId) {
        LoanRequest loan = loanRequestRepository.findDetailedById(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan request not found with id: " + loanId));
        if (loan.getStatus() != LoanStatus.PENDING) {
            throw new ConflictException("Only PENDING requests can be declined; current status: " + loan.getStatus());
        }

        loan.setStatus(LoanStatus.DECLINED);
        LoanRequest saved = loanRequestRepository.save(loan);

        notificationService.createDecisionNotification(
                saved.getStudent(),
                saved.getId(),
                "Your loan request #" + saved.getId() + " for " + saved.getItem().getName() + " was DECLINED."
        );
        return LoanResponseDTO.from(saved);
    }

    @Override
    public LoanResponseDTO cancelLoan(Long loanId, UserPrincipal principal) {
        LoanRequest loan = loanRequestRepository.findDetailedById(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan request not found with id: " + loanId));
        if (!loan.getStudent().getId().equals(principal.getId())) {
            throw new ForbiddenException("You can only cancel your own loan requests");
        }
        if (loan.getStatus() != LoanStatus.PENDING && loan.getStatus() != LoanStatus.APPROVED) {
            throw new ConflictException("Only PENDING or APPROVED requests can be cancelled; current status: " + loan.getStatus());
        }

        loan.setStatus(LoanStatus.CANCELLED);
        return LoanResponseDTO.from(loanRequestRepository.save(loan));
    }

    @Override
    public LoanResponseDTO recordPickup(Long loanId) {
        Long itemId = loanRequestRepository.findItemIdById(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan request not found with id: " + loanId));

        EquipmentItem lockedItem = equipmentItemRepository.findByIdForUpdate(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Equipment item not found with id: " + itemId));

        LoanRequest loan = loanRequestRepository.findDetailedById(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan request not found with id: " + loanId));
        if (loan.getStatus() != LoanStatus.APPROVED) {
            throw new ConflictException("Only APPROVED loans can be picked up; current status: " + loan.getStatus());
        }

        // Verify the physical item has been returned from any previous loan
        boolean stillCheckedOut = loanRequestRepository.existsByItemIdAndStatusAndIdNot(
                lockedItem.getId(), LoanStatus.CHECKED_OUT, loan.getId()
        );
        if (stillCheckedOut) {
            throw new ConflictException("Equipment item has not been physically returned from a previous loan");
        }

        loan.setStatus(LoanStatus.CHECKED_OUT);
        loan.setPickupAt(LocalDateTime.now());
        return LoanResponseDTO.from(loanRequestRepository.save(loan));
    }

    @Override
    public LoanResponseDTO recordReturn(Long loanId) {
        LoanRequest loan = loanRequestRepository.findDetailedById(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan request not found with id: " + loanId));
        if (loan.getStatus() != LoanStatus.CHECKED_OUT) {
            throw new ConflictException("Only CHECKED_OUT loans can be returned; current status: " + loan.getStatus());
        }

        loan.setStatus(LoanStatus.RETURNED);
        loan.setReturnedAt(LocalDateTime.now());
        return LoanResponseDTO.from(loanRequestRepository.save(loan));
    }
}
