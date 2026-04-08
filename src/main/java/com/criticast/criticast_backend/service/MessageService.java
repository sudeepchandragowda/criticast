package com.criticast.criticast_backend.service;

import com.criticast.criticast_backend.dto.ConversationDto;
import com.criticast.criticast_backend.dto.MessageDto;
import com.criticast.criticast_backend.entity.Conversation;
import com.criticast.criticast_backend.entity.Message;
import com.criticast.criticast_backend.entity.User;
import com.criticast.criticast_backend.exception.BadRequestException;
import com.criticast.criticast_backend.exception.NotFoundException;
import com.criticast.criticast_backend.repository.ConversationRepository;
import com.criticast.criticast_backend.repository.IdeaRepository;
import com.criticast.criticast_backend.repository.MessageRepository;
import com.criticast.criticast_backend.repository.ShortlistRepository;
import com.criticast.criticast_backend.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MessageService {

    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final IdeaRepository ideaRepository;
    private final UserRepository userRepository;
    private final ShortlistRepository shortlistRepository;

    public MessageService(ConversationRepository conversationRepository,
                          MessageRepository messageRepository,
                          IdeaRepository ideaRepository,
                          UserRepository userRepository,
                          ShortlistRepository shortlistRepository) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.ideaRepository = ideaRepository;
        this.userRepository = userRepository;
        this.shortlistRepository = shortlistRepository;
    }

    @Transactional
    public ConversationDto startOrGetConversation(Long ideaId, Long producerId, String callerEmail) {
        User caller = getUser(callerEmail);
        User producer = userRepository.findById(producerId)
                .orElseThrow(() -> new NotFoundException("Producer not found"));

        var idea = ideaRepository.findWithCreatorById(ideaId)
                .orElseThrow(() -> new NotFoundException("Idea not found"));

        User creator = idea.getCreator();

        if (!caller.getId().equals(producer.getId()) && !caller.getId().equals(creator.getId())) {
            throw new BadRequestException("You are not a participant in this conversation");
        }

        if (!shortlistRepository.existsByProducerIdAndIdeaId(producerId, ideaId)) {
            throw new BadRequestException("A conversation can only be started after the producer shortlists the idea");
        }

        Conversation conv = conversationRepository.findByProducerIdAndIdeaId(producerId, ideaId)
                .orElseGet(() -> {
                    Conversation c = new Conversation();
                    c.setProducer(producer);
                    c.setCreator(creator);
                    c.setIdea(idea);
                    return conversationRepository.save(c);
                });

        var lastMsg = messageRepository.findTopByConversationIdOrderByCreatedAtDesc(conv.getId()).orElse(null);
        long unread = messageRepository.countByConversationIdAndReadFalseAndSenderIdNot(conv.getId(), caller.getId());

        return toConversationDto(conv, caller, lastMsg, unread);
    }

    @Transactional
    public MessageDto sendMessage(Long conversationId, String body, String senderEmail) {
        if (body == null || body.isBlank()) {
            throw new BadRequestException("Message body cannot be empty");
        }

        User sender = getUser(senderEmail);
        Conversation conv = getConversationAsParticipant(conversationId, sender.getId());

        Message msg = new Message();
        msg.setConversation(conv);
        msg.setSender(sender);
        msg.setBody(body.trim());
        messageRepository.save(msg);

        return toMessageDto(msg);
    }

    @Transactional
    public List<MessageDto> getMessages(Long conversationId, String userEmail) {
        User user = getUser(userEmail);
        getConversationAsParticipant(conversationId, user.getId());

        messageRepository.markReadForConversation(conversationId, user.getId());

        return messageRepository.findByConversationIdOrderByCreatedAtAsc(conversationId)
                .stream()
                .map(this::toMessageDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ConversationDto> getConversations(String userEmail) {
        User user = getUser(userEmail);
        return conversationRepository.findAllByParticipant(user.getId())
                .stream()
                .map(conv -> {
                    var lastMsg = messageRepository.findTopByConversationIdOrderByCreatedAtDesc(conv.getId()).orElse(null);
                    long unread = messageRepository.countByConversationIdAndReadFalseAndSenderIdNot(conv.getId(), user.getId());
                    return toConversationDto(conv, user, lastMsg, unread);
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(String userEmail) {
        User user = getUser(userEmail);
        return messageRepository.countUnreadForUser(user.getId());
    }

    private Conversation getConversationAsParticipant(Long conversationId, Long userId) {
        Conversation conv = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new NotFoundException("Conversation not found"));
        if (!conv.getProducer().getId().equals(userId) && !conv.getCreator().getId().equals(userId)) {
            throw new BadRequestException("You are not a participant in this conversation");
        }
        return conv;
    }

    private User getUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("User not found"));
    }

    private ConversationDto toConversationDto(Conversation conv, User currentUser, Message lastMsg, long unread) {
        User otherParty = conv.getProducer().getId().equals(currentUser.getId())
                ? conv.getCreator()
                : conv.getProducer();
        return new ConversationDto(
                conv.getId(),
                conv.getIdea().getId(),
                conv.getIdea().getTitle(),
                otherParty.getId(),
                otherParty.getName(),
                lastMsg != null ? lastMsg.getBody() : null,
                lastMsg != null ? lastMsg.getCreatedAt() : null,
                unread
        );
    }

    private MessageDto toMessageDto(Message msg) {
        return new MessageDto(
                msg.getId(),
                msg.getSender().getId(),
                msg.getSender().getName(),
                msg.getBody(),
                msg.isRead(),
                msg.getCreatedAt()
        );
    }
}
