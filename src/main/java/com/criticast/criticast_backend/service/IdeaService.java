package com.criticast.criticast_backend.service;

import com.criticast.criticast_backend.dto.UpdateIdeaDto;
import com.criticast.criticast_backend.entity.Idea;
import com.criticast.criticast_backend.entity.User;
import com.criticast.criticast_backend.entity.enums.IdeaGenre;
import com.criticast.criticast_backend.entity.enums.IdeaStatus;
import com.criticast.criticast_backend.entity.enums.UserRole;
import com.criticast.criticast_backend.exception.BadRequestException;
import com.criticast.criticast_backend.exception.NotFoundException;
import com.criticast.criticast_backend.repository.IdeaRepository;
import com.criticast.criticast_backend.repository.ReviewRepository;
import com.criticast.criticast_backend.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class IdeaService {

    private final IdeaRepository ideaRepository;
    private final UserRepository userRepository;
    private final ReviewRepository reviewRepository;
    private final EmailService emailService;

    private static final List<IdeaStatus> VISIBLE_STATUSES =
            List.of(IdeaStatus.PUBLISHED, IdeaStatus.SHORTLISTED);

    public IdeaService(IdeaRepository ideaRepository,
                       UserRepository userRepository,
                       ReviewRepository reviewRepository,
                       EmailService emailService) {
        this.ideaRepository = ideaRepository;
        this.userRepository = userRepository;
        this.reviewRepository = reviewRepository;
        this.emailService = emailService;
    }

    @Transactional
    public Idea createIdea(String title, String description, String genre, String scriptUrl, String videoUrl, String creatorEmail) {
        User creator = userRepository.findByEmail(creatorEmail)
                .orElseThrow(() -> new NotFoundException("User not found"));

        Idea idea = new Idea();
        idea.setTitle(title.trim());
        idea.setDescription(description.trim());
        idea.setGenre(parseGenre(genre));
        idea.setScriptUrl(scriptUrl);
        idea.setVideoUrl(videoUrl);
        idea.setCreator(creator);
        idea.setStatus(IdeaStatus.DRAFT);

        return ideaRepository.save(idea);
    }

    @Transactional
    public Idea publishIdea(Long ideaId, String requesterEmail) {
        Idea idea = loadWithCreator(ideaId);
        assertOwnerOrAdmin(idea, requesterEmail);

        if (idea.getStatus() != IdeaStatus.DRAFT) {
            throw new BadRequestException("Only DRAFT ideas can be published");
        }

        idea.setStatus(IdeaStatus.PUBLISHED);
        return ideaRepository.save(idea);
    }

    @Transactional
    public Idea shortlistIdea(Long ideaId, String requesterEmail) {
        Idea idea = loadWithCreator(ideaId);
        User requester = getUser(requesterEmail);

        boolean isProducerOrAdmin = requester.getRole() == UserRole.PRODUCER
                || requester.getRole() == UserRole.ADMIN;
        if (!isProducerOrAdmin) {
            throw new BadRequestException("Only producers or admins can shortlist an idea");
        }
        if (idea.getStatus() == IdeaStatus.DRAFT) {
            throw new BadRequestException("Cannot shortlist a DRAFT idea — publish it first");
        }
        if (idea.getStatus() == IdeaStatus.SHORTLISTED) {
            throw new BadRequestException("Idea is already shortlisted");
        }

        idea.setStatus(IdeaStatus.SHORTLISTED);
        Idea saved = ideaRepository.save(idea);

        // Notify the creator by email
        emailService.sendShortlistNotification(
                idea.getCreator().getEmail(),
                idea.getCreator().getName(),
                idea.getTitle(),
                idea.getId()
        );

        return saved;
    }

    @Transactional
    public Idea updateIdea(Long ideaId, UpdateIdeaDto dto, String requesterEmail) {
        Idea idea = loadWithCreator(ideaId);
        assertOwnerOrAdmin(idea, requesterEmail);

        idea.setTitle(dto.getTitle().trim());
        idea.setDescription(dto.getDescription().trim());
        idea.setGenre(parseGenre(dto.getGenre()));
        if (dto.getScriptUrl() != null) {
            idea.setScriptUrl(dto.getScriptUrl());
        }
        if (dto.getVideoUrl() != null) {
            idea.setVideoUrl(dto.getVideoUrl());
        }
        return ideaRepository.save(idea);
    }

    @Transactional
    public void deleteIdea(Long ideaId, String requesterEmail) {
        Idea idea = loadWithCreator(ideaId);
        assertOwnerOrAdmin(idea, requesterEmail);

        if (idea.getStatus() != IdeaStatus.DRAFT) {
            throw new BadRequestException("Only DRAFT ideas can be deleted");
        }

        ideaRepository.delete(idea);
    }

    @Transactional(readOnly = true)
    public Page<Idea> getIdeasByCreatorId(Long creatorId, int page, int size) {
        return ideaRepository.findByCreatorIdOrderByCreatedAtDesc(creatorId, pageable(page, size));
    }

    @Transactional(readOnly = true)
    public Page<Idea> getMyIdeas(String email, int page, int size) {
        User user = getUser(email);
        return ideaRepository.findByCreatorIdOrderByCreatedAtDesc(user.getId(), pageable(page, size));
    }

    @Transactional(readOnly = true)
    public Idea getIdeaById(Long ideaId) {
        return ideaRepository.findWithCreatorById(ideaId)
                .orElseThrow(() -> new NotFoundException("Idea not found"));
    }

    @Transactional(readOnly = true)
    public Page<Idea> getIdeasByGenre(IdeaGenre genre, int page, int size) {
        return ideaRepository.findByGenre(genre, pageable(page, size));
    }

    @Transactional(readOnly = true)
    public Page<Idea> getTopIdeas(int page, int size) {
        return ideaRepository
                .findAllByStatusInOrderByAvgRatingDescTotalReviewsDescCreatedAtDesc(
                        VISIBLE_STATUSES, pageable(page, size));
    }

    @Transactional(readOnly = true)
    public Page<Idea> browseIdeas(String search, IdeaGenre genre, int page, int size) {
        Pageable pageable = pageable(page, size);
        if (search != null && !search.isBlank()) {
            return ideaRepository.searchByStatusesAndQuery(VISIBLE_STATUSES, search.trim(), pageable);
        }
        if (genre != null) {
            return ideaRepository.findByStatusesAndGenre(VISIBLE_STATUSES, genre, pageable);
        }
        return ideaRepository
                .findAllByStatusInOrderByAvgRatingDescTotalReviewsDescCreatedAtDesc(
                        VISIBLE_STATUSES, pageable);
    }

    @Transactional(readOnly = true)
    public Page<Idea> getRecommendations(String email, int page, int size) {
        User user = getUser(email);
        Pageable pageable = pageable(page, size);

        // Find genres the user has rated 4-5 stars
        List<IdeaGenre> preferredGenres = reviewRepository
                .findTopGenresByReviewer(user.getId(), PageRequest.of(0, 3));

        if (preferredGenres.isEmpty()) {
            // No review history yet — return top-rated unreviewed ideas
            return ideaRepository.findTopUnreviewedIdeas(IdeaStatus.PUBLISHED, user.getId(), pageable);
        }

        return ideaRepository.findRecommendedIdeas(
                IdeaStatus.PUBLISHED, preferredGenres, user.getId(), pageable);
    }

    // --- helpers ---

    private Idea loadWithCreator(Long ideaId) {
        return ideaRepository.findWithCreatorById(ideaId)
                .orElseThrow(() -> new NotFoundException("Idea not found"));
    }

    private User getUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("User not found"));
    }

    private void assertOwnerOrAdmin(Idea idea, String requesterEmail) {
        User requester = getUser(requesterEmail);
        boolean isOwner = idea.getCreator().getId().equals(requester.getId());
        boolean isAdmin = requester.getRole() == UserRole.ADMIN;
        if (!isOwner && !isAdmin) {
            throw new BadRequestException("You do not have permission to modify this idea");
        }
    }

    private IdeaGenre parseGenre(String genre) {
        if (genre == null || genre.isBlank()) return IdeaGenre.OTHER;
        try {
            return IdeaGenre.valueOf(genre.trim().toUpperCase().replace("-", "_").replace(" ", "_"));
        } catch (IllegalArgumentException e) {
            return IdeaGenre.OTHER;
        }
    }

    private Pageable pageable(int page, int size) {
        return PageRequest.of(Math.max(page, 0), size <= 0 ? 10 : Math.min(size, 100));
    }
}
