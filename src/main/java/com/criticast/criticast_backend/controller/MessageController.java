package com.criticast.criticast_backend.controller;

import com.criticast.criticast_backend.dto.ConversationDto;
import com.criticast.criticast_backend.dto.MessageDto;
import com.criticast.criticast_backend.dto.SendMessageRequest;
import com.criticast.criticast_backend.service.MessageService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/messages")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    @PostMapping("/conversations")
    public ResponseEntity<ConversationDto> startOrGetConversation(
            @RequestParam Long ideaId,
            @RequestParam Long producerId,
            Authentication auth
    ) {
        return ResponseEntity.ok(messageService.startOrGetConversation(ideaId, producerId, auth.getName()));
    }

    @GetMapping("/conversations")
    public ResponseEntity<List<ConversationDto>> getConversations(Authentication auth) {
        return ResponseEntity.ok(messageService.getConversations(auth.getName()));
    }

    @PostMapping("/conversations/{conversationId}/messages")
    public ResponseEntity<MessageDto> sendMessage(
            @PathVariable Long conversationId,
            @RequestBody SendMessageRequest request,
            Authentication auth
    ) {
        return ResponseEntity.ok(messageService.sendMessage(conversationId, request.body(), auth.getName()));
    }

    @GetMapping("/conversations/{conversationId}/messages")
    public ResponseEntity<List<MessageDto>> getMessages(
            @PathVariable Long conversationId,
            Authentication auth
    ) {
        return ResponseEntity.ok(messageService.getMessages(conversationId, auth.getName()));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<Map<String, Long>> getUnreadCount(Authentication auth) {
        return ResponseEntity.ok(Map.of("count", messageService.getUnreadCount(auth.getName())));
    }
}
