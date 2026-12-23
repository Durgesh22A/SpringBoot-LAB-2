package com.campus.lending.dto.loan;

import com.campus.lending.model.LoanRequest;
import com.campus.lending.model.LoanStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class LoanResponseDTO {

    private Long id;
    private Long studentId;
    private String studentName;
    private Long itemId;
    private String itemName;
    private String assetTag;
    private LocalDate startDate;
    private LocalDate endDate;
    private LoanStatus status;
    private LocalDateTime pickupAt;
    private LocalDateTime returnedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public LoanResponseDTO() {}

    public static LoanResponseDTO from(LoanRequest loan) {
        LoanResponseDTO dto = new LoanResponseDTO();
        dto.id = loan.getId();
        dto.studentId = loan.getStudent().getId();
        dto.studentName = loan.getStudent().getName();
        dto.itemId = loan.getItem().getId();
        dto.itemName = loan.getItem().getName();
        dto.assetTag = loan.getItem().getAssetTag();
        dto.startDate = loan.getStartDate();
        dto.endDate = loan.getEndDate();
        dto.status = loan.getStatus();
        dto.pickupAt = loan.getPickupAt();
        dto.returnedAt = loan.getReturnedAt();
        dto.createdAt = loan.getCreatedAt();
        dto.updatedAt = loan.getUpdatedAt();
        return dto;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }
    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }
    public Long getItemId() { return itemId; }
    public void setItemId(Long itemId) { this.itemId = itemId; }
    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }
    public String getAssetTag() { return assetTag; }
    public void setAssetTag(String assetTag) { this.assetTag = assetTag; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public LoanStatus getStatus() { return status; }
    public void setStatus(LoanStatus status) { this.status = status; }
    public LocalDateTime getPickupAt() { return pickupAt; }
    public void setPickupAt(LocalDateTime pickupAt) { this.pickupAt = pickupAt; }
    public LocalDateTime getReturnedAt() { return returnedAt; }
    public void setReturnedAt(LocalDateTime returnedAt) { this.returnedAt = returnedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
