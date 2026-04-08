package com.criticast.criticast_backend.service;

import com.criticast.criticast_backend.entity.Idea;
import com.criticast.criticast_backend.entity.Shortlist;
import com.criticast.criticast_backend.entity.User;
import com.criticast.criticast_backend.entity.enums.IdeaStatus;
import com.criticast.criticast_backend.entity.enums.NotificationType;
import com.criticast.criticast_backend.entity.enums.UserRole;
import com.criticast.criticast_backend.exception.BadRequestException;
import com.criticast.criticast_backend.exception.NotFoundException;
import com.criticast.criticast_backend.repository.IdeaRepository;
import com.criticast.criticast_backend.repository.ShortlistRepository;
import com.criticast.criticast_backend.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ShortlistService {

    private final ShortlistRepository shortlistRepository;
    private final IdeaRepository ideaRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;
    private final NotificationService notificationService;

    public ShortlistService(ShortlistRepository shortlistRepository,
                            IdeaRepository ideaRepository,
                            UserRepository userRepository,
                            EmailService emailService,
                            NotificationService notificationService) {
        this.shortlistRepository = shortlistRepository;
        this.ideaRepository = ideaRepository;
        this.userRepository = userRepository;
        this.emailService = emailService;
        this.notificationService = notificationService;
    }

    @Transactional
    public void addShortlist(Long ideaId, String producerEmail) {
        User producer = getUser(producerEmail);
        assertProducerOrAdmin(producer);

        Idea idea = ideaRepository.findWithCreatorById(ideaId)
                .orElseThrow(() -> new NotFoundException("Idea not found"));

        if (idea.getStatus() != IdeaStatus.PUBLISHED) {
            throw new BadRequestException("Only published ideas can be shortlisted");
        }
        if (idea.getCreator().getId().equals(producer.getId())) {
            throw new BadRequestException("You cannot shortlist your own idea");
        }
        if (shortlistRepository.existsByProducerIdAndIdeaId(producer.getId(), ideaId)) {
            throw new BadRequestException("You have already shortlisted this idea");
        }

        Shortlist shortlist = new Shortlist();
        shortlist.setProducer(producer);
        shortlist.setIdea(idea);
        shortlistRepository.save(shortlist);

        emailService.sendShortlistNotification(
                idea.getCreator().getEmail(),
                idea.getCreator().getName(),
                idea.getTitle(),
                idea.getId()
        );

        notificationService.create(
                idea.getCreator(),
                NotificationType.SHORTLISTED,
                "Your idea \"" + idea.getTitle() + "\" was shortlisted by a producer.",
                idea.getId()
        );
    }

    @Transactional
    public void removeShortlist(Long ideaId, String producerEmail) {
        User producer = getUser(producerEmail);
        Shortlist shortlist = shortlistRepository.findByProducerIdAndIdeaId(producer.getId(), ideaId)
                .orElseThrow(() -> new NotFoundException("Shortlist entry not found"));
        shortlistRepository.delete(shortlist);
    }

    @Transactional(readOnly = true)
    public boolean isShortlisted(Long ideaId, String producerEmail) {
        User producer = getUser(producerEmail);
        return shortlistRepository.existsByProducerIdAndIdeaId(producer.getId(), ideaId);
    }

    @Transactional(readOnly = true)
    public List<Idea> getShortlistedIdeas(String producerEmail) {
        User producer = getUser(producerEmail);
        return shortlistRepository.findByProducerIdWithIdea(producer.getId())
                .stream()
                .map(Shortlist::getIdea)
                .toList();
    }

    private User getUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("User not found"));
    }

    private void assertProducerOrAdmin(User user) {
        if (user.getRole() != UserRole.PRODUCER && user.getRole() != UserRole.ADMIN) {
            throw new BadRequestException("Only producers or admins can shortlist ideas");
        }
    }
}
