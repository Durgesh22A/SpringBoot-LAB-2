package com.campus.lending.service;

import com.campus.lending.dto.notification.NotificationResponseDTO;
import com.campus.lending.model.User;

import java.util.List;

public interface NotificationService {
    void createDecisionNotification(User recipient, Long loanRequestId, String message);
    List<NotificationResponseDTO> getNotificationsForUser(Long userId);
}
