package com.campus.lending.dto.notification;

import com.campus.lending.model.Notification;

import java.time.LocalDateTime;

public class NotificationResponseDTO {

    private Long id;
    private Long loanRequestId;
    private String message;
    private boolean read;
    private LocalDateTime createdAt;

    public NotificationResponseDTO() {}

    public static NotificationResponseDTO from(Notification notification) {
        NotificationResponseDTO dto = new NotificationResponseDTO();
        dto.id = notification.getId();
        dto.loanRequestId = notification.getLoanRequestId();
        dto.message = notification.getMessage();
        dto.read = notification.isRead();
        dto.createdAt = notification.getCreatedAt();
        return dto;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getLoanRequestId() { return loanRequestId; }
    public void setLoanRequestId(Long loanRequestId) { this.loanRequestId = loanRequestId; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
