package com.criticast.criticast_backend.service;

import com.criticast.criticast_backend.dto.NotificationDto;
import com.criticast.criticast_backend.entity.Notification;
import com.criticast.criticast_backend.entity.User;
import com.criticast.criticast_backend.entity.enums.NotificationType;
import com.criticast.criticast_backend.repository.NotificationRepository;
import com.criticast.criticast_backend.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationService(NotificationRepository notificationRepository,
                               UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public void create(User recipient, NotificationType type, String message, Long ideaId, Long actorId) {
        Notification n = new Notification();
        n.setRecipient(recipient);
        n.setType(type);
        n.setMessage(message);
        n.setIdeaId(ideaId);
        n.setActorId(actorId);
        notificationRepository.save(n);
    }

    @Transactional(readOnly = true)
    public List<NotificationDto> getForUser(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return notificationRepository
                .findByRecipientIdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return notificationRepository.countByRecipientIdAndReadFalse(user.getId());
    }

    @Transactional
    public void markAllRead(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        notificationRepository.markAllReadForRecipient(user.getId());
    }

    private NotificationDto toDto(Notification n) {
        return new NotificationDto(
                n.getId(), n.getType().name(), n.getMessage(),
                n.getIdeaId(), n.getActorId(), n.isRead(), n.getCreatedAt()
        );
    }
}
