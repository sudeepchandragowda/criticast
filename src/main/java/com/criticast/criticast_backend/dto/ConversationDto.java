package com.criticast.criticast_backend.dto;

import java.time.LocalDateTime;

public record ConversationDto(
        Long id,
        Long ideaId,
        String ideaTitle,
        Long otherPartyId,
        String otherPartyName,
        String lastMessage,
        LocalDateTime lastMessageAt,
        long unreadCount
) {}
