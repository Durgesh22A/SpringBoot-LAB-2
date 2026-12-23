package com.campus.lending.service.Impl;

import com.campus.lending.dto.notification.NotificationResponseDTO;
import com.campus.lending.model.Notification;
import com.campus.lending.model.User;
import com.campus.lending.repository.NotificationRepository;
import com.campus.lending.service.NotificationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationServiceImpl(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Override
    public void createDecisionNotification(User recipient, Long loanRequestId, String message) {
        notificationRepository.save(new Notification(recipient, loanRequestId, message));
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationResponseDTO> getNotificationsForUser(Long userId) {
        return notificationRepository.findByRecipientIdOrderByCreatedAtDesc(userId).stream()
                .map(NotificationResponseDTO::from)
                .toList();
    }
}
