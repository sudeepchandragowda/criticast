package com.criticast.criticast_backend.service;

import com.criticast.criticast_backend.dto.UpdateIdeaDto;
import com.criticast.criticast_backend.entity.Idea;
import com.criticast.criticast_backend.entity.User;
import com.criticast.criticast_backend.entity.enums.IdeaCategory;
import com.criticast.criticast_backend.entity.enums.IdeaGenre;
import com.criticast.criticast_backend.entity.enums.IdeaStatus;
import com.criticast.criticast_backend.entity.enums.NotificationType;
import com.criticast.criticast_backend.entity.enums.UserRole;
import com.criticast.criticast_backend.exception.BadRequestException;
import com.criticast.criticast_backend.exception.NotFoundException;
import com.criticast.criticast_backend.repository.FollowRepository;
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
    private final FollowRepository followRepository;
    private final NotificationService notificationService;

    private static final List<IdeaStatus> VISIBLE_STATUSES =
            List.of(IdeaStatus.PUBLISHED);

    public IdeaService(IdeaRepository ideaRepository,
                       UserRepository userRepository,
                       ReviewRepository reviewRepository,
                       EmailService emailService,
                       FollowRepository followRepository,
                       NotificationService notificationService) {
        this.ideaRepository = ideaRepository;
        this.userRepository = userRepository;
        this.reviewRepository = reviewRepository;
        this.emailService = emailService;
        this.followRepository = followRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public Idea createIdea(String title, String description, String category, String genre, String scriptUrl, String videoUrl, String creatorEmail) {
        User creator = userRepository.findByEmail(creatorEmail)
                .orElseThrow(() -> new NotFoundException("User not found"));

        Idea idea = new Idea();
        IdeaCategory parsedCategory = parseCategory(category);
        idea.setTitle(title.trim());
        idea.setDescription(description.trim());
        idea.setCategory(parsedCategory);
        idea.setGenre(parseGenre(genre));
        idea.setScriptUrl(scriptUrl);
        idea.setVideoUrl(videoUrl);
        idea.setCreator(creator);
        idea.setStatus(IdeaStatus.DRAFT);
        if (parsedCategory == IdeaCategory.STORY) {
            idea.setWordCount(computeWordCount(description));
        }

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
        ideaRepository.save(idea);

        followRepository.findByCreatorId(idea.getCreator().getId()).forEach(follow ->
            notificationService.create(
                follow.getFollower(),
                NotificationType.NEW_IDEA,
                idea.getCreator().getName() + " published a new idea: \"" + idea.getTitle() + "\"",
                idea.getId(),
                null
            )
        );

        return idea;
    }

    @Transactional
    public Idea unpublishIdea(Long ideaId) {
        Idea idea = ideaRepository.findById(ideaId)
                .orElseThrow(() -> new NotFoundException("Idea not found"));
        if (idea.getStatus() != IdeaStatus.PUBLISHED) {
            throw new BadRequestException("Only PUBLISHED ideas can be unpublished");
        }
        idea.setStatus(IdeaStatus.DRAFT);
        return ideaRepository.save(idea);
    }

    @Transactional
    public Idea updateIdea(Long ideaId, UpdateIdeaDto dto, String requesterEmail) {
        Idea idea = loadWithCreator(ideaId);
        assertOwnerOrAdmin(idea, requesterEmail);

        IdeaCategory parsedCategory = parseCategory(dto.getCategory());
        idea.setTitle(dto.getTitle().trim());
        idea.setDescription(dto.getDescription().trim());
        idea.setCategory(parsedCategory);
        idea.setGenre(parseGenre(dto.getGenre()));
        if (dto.getScriptUrl() != null) {
            idea.setScriptUrl(dto.getScriptUrl());
        }
        if (dto.getVideoUrl() != null) {
            idea.setVideoUrl(dto.getVideoUrl());
        }
        if (parsedCategory == IdeaCategory.STORY) {
            idea.setWordCount(computeWordCount(dto.getDescription()));
        }
        return ideaRepository.save(idea);
    }

    @Transactional
    public void deleteIdea(Long ideaId, String requesterEmail) {
        Idea idea = loadWithCreator(ideaId);
        User requester = getUser(requesterEmail);
        assertOwnerOrAdmin(idea, requesterEmail);

        boolean isAdmin = requester.getRole() == UserRole.ADMIN;
        if (!isAdmin && idea.getStatus() != IdeaStatus.DRAFT) {
            throw new BadRequestException("Only DRAFT ideas can be deleted");
        }

        ideaRepository.delete(idea);
    }

    @Transactional(readOnly = true)
    public Page<Idea> getAllForAdmin(String search, int page, int size) {
        if (search != null && !search.isBlank()) {
            return ideaRepository.findByTitleContainingIgnoreCase(search.trim(), pageable(page, size));
        }
        return ideaRepository.findAllByOrderByCreatedAtDesc(pageable(page, size));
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

    @Transactional
    public Idea getIdeaById(Long ideaId, String viewerEmail, boolean skipView) {
        Idea idea = ideaRepository.findWithCreatorById(ideaId)
                .orElseThrow(() -> new NotFoundException("Idea not found"));
        boolean isOwner = viewerEmail != null &&
                idea.getCreator().getEmail().equals(viewerEmail);
        if (!skipView && !isOwner) {
            idea.setViewCount(idea.getViewCount() + 1);
            ideaRepository.save(idea);
        }
        return idea;
    }

    @Transactional(readOnly = true)
    public Page<Idea> getIdeasByGenre(IdeaGenre genre, int page, int size) {
        return ideaRepository.findByGenre(genre, pageable(page, size));
    }

    @Transactional(readOnly = true)
    public Page<Idea> getTopIdeas(int page, int size) {
        return ideaRepository.findByStatusesOrderByFeedScoreDesc(VISIBLE_STATUSES, pageable(page, size));
    }

    @Transactional(readOnly = true)
    public Page<Idea> browseIdeas(String search, IdeaGenre genre, IdeaCategory category, int page, int size) {
        Pageable pageable = pageable(page, size);
        if (search != null && !search.isBlank()) {
            // Search results sorted by relevance (avgRating) — feed_score less meaningful for keyword matches
            return ideaRepository.searchByStatusesAndQuery(VISIBLE_STATUSES, search.trim(), pageable);
        }
        if (genre != null) {
            // Genre filter applies to CONTENT and STORY; default to CONTENT if category unspecified
            IdeaCategory genreCategory = (category == IdeaCategory.STORY) ? IdeaCategory.STORY : IdeaCategory.CONTENT;
            return ideaRepository.findByStatusesAndCategoryAndGenreOrderByFeedScoreDesc(
                    VISIBLE_STATUSES, genreCategory, genre, pageable);
        }
        if (category != null) {
            return ideaRepository.findByStatusesAndCategoryOrderByFeedScoreDesc(VISIBLE_STATUSES, category, pageable);
        }
        return ideaRepository.findByStatusesOrderByFeedScoreDesc(VISIBLE_STATUSES, pageable);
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

    @Transactional(readOnly = true)
    public Page<Idea> getFollowingFeed(String email, int page, int size) {
        User user = getUser(email);
        List<Long> creatorIds = followRepository.findByFollowerId(user.getId())
                .stream()
                .map(f -> f.getCreator().getId())
                .toList();
        if (creatorIds.isEmpty()) {
            return Page.empty(pageable(page, size));
        }
        return ideaRepository.findByCreatorIdsAndStatusOrderByFeedScoreDesc(creatorIds, IdeaStatus.PUBLISHED, pageable(page, size));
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

    private IdeaCategory parseCategory(String category) {
        if (category == null || category.isBlank()) return IdeaCategory.CONTENT;
        try {
            return IdeaCategory.valueOf(category.trim().toUpperCase().replace("-", "_").replace(" ", "_"));
        } catch (IllegalArgumentException e) {
            return IdeaCategory.CONTENT;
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

    private int computeWordCount(String html) {
        if (html == null || html.isBlank()) return 0;
        String plain = html.replaceAll("<[^>]+>", " ").replaceAll("\\s+", " ").trim();
        if (plain.isEmpty()) return 0;
        return plain.split("\\s+").length;
    }

    private Pageable pageable(int page, int size) {
        return PageRequest.of(Math.max(page, 0), size <= 0 ? 10 : Math.min(size, 100));
    }
}
