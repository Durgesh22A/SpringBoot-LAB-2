package com.campus.lending.dto.loan;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public class CreateLoanRequestDTO {

    @NotNull(message = "itemId is required")
    private Long itemId;

    @NotNull(message = "startDate is required")
    private LocalDate startDate;

    @NotNull(message = "endDate is required")
    private LocalDate endDate;

    public CreateLoanRequestDTO() {}

    public CreateLoanRequestDTO(Long itemId, LocalDate startDate, LocalDate endDate) {
        this.itemId = itemId;
        this.startDate = startDate;
        this.endDate = endDate;
    }

    public Long getItemId() { return itemId; }
    public void setItemId(Long itemId) { this.itemId = itemId; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
}
