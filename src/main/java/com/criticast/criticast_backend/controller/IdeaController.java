package com.criticast.criticast_backend.controller;

import com.criticast.criticast_backend.dto.AddReviewDto;
import com.criticast.criticast_backend.dto.CreateIdeaDto;
import com.criticast.criticast_backend.dto.CreateReviewDto;
import com.criticast.criticast_backend.dto.IdeaResponseDto;
import com.criticast.criticast_backend.dto.RecommendationDto;
import com.criticast.criticast_backend.dto.ReviewResponseDto;
import com.criticast.criticast_backend.dto.ReviewSummaryDto;
import com.criticast.criticast_backend.dto.UpdateIdeaDto;
import com.criticast.criticast_backend.entity.Idea;
import com.criticast.criticast_backend.entity.Review;
import com.criticast.criticast_backend.entity.enums.IdeaCategory;
import com.criticast.criticast_backend.entity.enums.IdeaGenre;
import com.criticast.criticast_backend.repository.CollaborationRepository;
import com.criticast.criticast_backend.repository.ShortlistRepository;
import com.criticast.criticast_backend.service.AiRecommendationService;
import com.criticast.criticast_backend.service.IdeaService;
import com.criticast.criticast_backend.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ideas")
public class IdeaController {

    private final IdeaService ideaService;
    private final ReviewService reviewService;
    private final AiRecommendationService aiRecommendationService;
    private final ShortlistRepository shortlistRepository;
    private final CollaborationRepository collaborationRepository;

    public IdeaController(IdeaService ideaService,
                          ReviewService reviewService,
                          AiRecommendationService aiRecommendationService,
                          ShortlistRepository shortlistRepository,
                          CollaborationRepository collaborationRepository) {
        this.ideaService = ideaService;
        this.reviewService = reviewService;
        this.aiRecommendationService = aiRecommendationService;
        this.shortlistRepository = shortlistRepository;
        this.collaborationRepository = collaborationRepository;
    }

    // Only CREATORs, PRODUCERs, and ADMINs can post ideas
    @PostMapping
    @PreAuthorize("hasAnyRole('CREATOR', 'SCOUT', 'ADMIN')")
    public ResponseEntity<IdeaResponseDto> createIdea(
            @Valid @RequestBody CreateIdeaDto dto,
            Authentication auth
    ) {
        Idea idea = ideaService.createIdea(dto.getTitle(), dto.getDescription(), dto.getCategory(), dto.getGenre(), dto.getScriptUrl(), dto.getVideoUrl(), auth.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(toDto(idea));
    }

    // Publish a DRAFT idea (owner or admin)
    @PatchMapping("/{ideaId}/publish")
    @PreAuthorize("hasAnyRole('CREATOR', 'SCOUT', 'ADMIN')")
    public ResponseEntity<IdeaResponseDto> publishIdea(
            @PathVariable Long ideaId,
            Authentication auth
    ) {
        return ResponseEntity.ok(toDto(ideaService.publishIdea(ideaId, auth.getName())));
    }

    // Admin: unpublish a PUBLISHED idea
    @PatchMapping("/{ideaId}/unpublish")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<IdeaResponseDto> unpublishIdea(@PathVariable Long ideaId) {
        return ResponseEntity.ok(toDto(ideaService.unpublishIdea(ideaId)));
    }

    // Update a DRAFT idea (owner or admin)
    @PutMapping("/{ideaId}")
    @PreAuthorize("hasAnyRole('CREATOR', 'SCOUT', 'ADMIN')")
    public ResponseEntity<IdeaResponseDto> updateIdea(
            @PathVariable Long ideaId,
            @Valid @RequestBody UpdateIdeaDto dto,
            Authentication auth
    ) {
        return ResponseEntity.ok(toDto(ideaService.updateIdea(ideaId, dto, auth.getName())));
    }

    // Delete a DRAFT idea (owner or admin)
    @DeleteMapping("/{ideaId}")
    @PreAuthorize("hasAnyRole('CREATOR', 'SCOUT', 'ADMIN')")
    public ResponseEntity<Void> deleteIdea(
            @PathVariable Long ideaId,
            Authentication auth
    ) {
        ideaService.deleteIdea(ideaId, auth.getName());
        return ResponseEntity.noContent().build();
    }

    // Admin — all ideas (any status), searchable
    @GetMapping("/admin/all")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<IdeaResponseDto>> adminGetAllIdeas(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ideaService.getAllForAdmin(search, page, size).map(this::toDto));
    }

    // My ideas — all ideas (including drafts) for the authenticated user
    @GetMapping("/my")
    public ResponseEntity<Page<IdeaResponseDto>> getMyIdeas(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Authentication auth
    ) {
        return ResponseEntity.ok(ideaService.getMyIdeas(auth.getName(), page, size).map(this::toDtoWithAnalytics));
    }

    // Browse endpoints — public (no auth required)

    // List published ideas — optionally filtered by search or genre
    @GetMapping
    public ResponseEntity<Page<IdeaResponseDto>> listIdeas(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String genre,
            @RequestParam(required = false) String category
    ) {
        IdeaGenre genreEnum = null;
        if (genre != null && !genre.isBlank()) {
            try { genreEnum = IdeaGenre.valueOf(genre.trim().toUpperCase()); } catch (IllegalArgumentException ignored) {}
        }
        IdeaCategory categoryEnum = null;
        if (category != null && !category.isBlank()) {
            try { categoryEnum = IdeaCategory.valueOf(category.trim().toUpperCase()); } catch (IllegalArgumentException ignored) {}
        }
        return ResponseEntity.ok(ideaService.browseIdeas(search, genreEnum, categoryEnum, page, size).map(this::toDto));
    }

    @GetMapping("/{ideaId}")
    public ResponseEntity<IdeaResponseDto> getIdeaById(
            @PathVariable Long ideaId,
            @RequestParam(defaultValue = "false") boolean skipView,
            Authentication auth
    ) {
        String viewerEmail = (auth != null && auth.isAuthenticated()) ? auth.getName() : null;
        Idea idea = ideaService.getIdeaById(ideaId, viewerEmail, skipView);
        return ResponseEntity.ok(viewerEmail != null ? toDto(idea) : toDtoGuest(idea));
    }

    @GetMapping("/genre/{genre}")
    public ResponseEntity<Page<IdeaResponseDto>> getIdeasByGenre(
            @PathVariable IdeaGenre genre,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(ideaService.getIdeasByGenre(genre, page, size).map(this::toDto));
    }

    @GetMapping("/top")
    public ResponseEntity<Page<IdeaResponseDto>> getTopIdeas(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(ideaService.getTopIdeas(page, size).map(this::toDto));
    }

    // AI-powered personalized recommendations based on review history
    @GetMapping("/recommendations")
    public ResponseEntity<List<RecommendationDto>> getRecommendations(Authentication auth) {
        return ResponseEntity.ok(aiRecommendationService.getRecommendations(auth.getName()));
    }

    // Following feed: published ideas from creators the current user follows
    @GetMapping("/following")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Page<IdeaResponseDto>> getFollowingFeed(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Authentication auth
    ) {
        return ResponseEntity.ok(
                ideaService.getFollowingFeed(auth.getName(), page, size).map(this::toDtoWithAnalytics));
    }

    @GetMapping("/{ideaId}/reviews/summary")
    public ResponseEntity<ReviewSummaryDto> getReviewSummary(@PathVariable Long ideaId) {
        return ResponseEntity.ok(reviewService.getReviewSummary(ideaId));
    }

    // Nested review endpoints — POST requires auth, GET is public
    @PostMapping("/{ideaId}/reviews")
    public ResponseEntity<ReviewResponseDto> addReview(
            @PathVariable Long ideaId,
            @Valid @RequestBody AddReviewDto dto,
            Authentication auth
    ) {
        Review saved = reviewService.addOrUpdateReview(
                ideaId, auth.getName(), dto.getRating(), dto.getComment());
        return ResponseEntity.status(HttpStatus.CREATED).body(toReviewDto(saved));
    }

    @GetMapping("/{ideaId}/reviews")
    public ResponseEntity<Page<ReviewResponseDto>> getReviews(
            @PathVariable Long ideaId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(reviewService.getReviewsByIdeaId(ideaId, page, size).map(this::toReviewDto));
    }

    @DeleteMapping("/{ideaId}/reviews/{reviewId}")
    public ResponseEntity<Void> deleteReview(
            @PathVariable Long ideaId,
            @PathVariable Long reviewId,
            Authentication auth
    ) {
        reviewService.deleteReview(reviewId, auth.getName());
        return ResponseEntity.noContent().build();
    }

    private static final int PREVIEW_CHARS = 600;

    private IdeaResponseDto toDto(Idea idea) {
        int collabCount = collaborationRepository.countByIdeaId(idea.getId());
        return new IdeaResponseDto(
                idea.getId(), idea.getTitle(), idea.getDescription(),
                idea.getCategory().name(), idea.getGenre().name(), idea.getStatus().name(),
                idea.getCreator().getId(), idea.getCreator().getName(),
                idea.getCreatedAt(), idea.getUpdatedAt(),
                idea.getTotalReviews(), idea.getAvgRating(),
                idea.getScriptUrl(), idea.getVideoUrl(), false,
                idea.getViewCount(), idea.getShortlistCount(), collabCount, idea.getWordCount(),
                idea.getCritiScore(), idea.getCritiScoreLabel()
        );
    }

    // Used for the creator's own dashboard — includes shortlist count per idea
    private IdeaResponseDto toDtoWithAnalytics(Idea idea) {
        int shortlistCount = shortlistRepository.countByIdeaId(idea.getId());
        int collabCount = collaborationRepository.countByIdeaId(idea.getId());
        return new IdeaResponseDto(
                idea.getId(), idea.getTitle(), idea.getDescription(),
                idea.getCategory().name(), idea.getGenre().name(), idea.getStatus().name(),
                idea.getCreator().getId(), idea.getCreator().getName(),
                idea.getCreatedAt(), idea.getUpdatedAt(),
                idea.getTotalReviews(), idea.getAvgRating(),
                idea.getScriptUrl(), idea.getVideoUrl(), false,
                idea.getViewCount(), shortlistCount, collabCount, idea.getWordCount(),
                idea.getCritiScore(), idea.getCritiScoreLabel()
        );
    }

    private IdeaResponseDto toDtoGuest(Idea idea) {
        String plain = idea.getDescription().replaceAll("<[^>]*>", "");
        boolean truncated = plain.length() > PREVIEW_CHARS;
        String preview = truncated ? plain.substring(0, PREVIEW_CHARS) + "…" : plain;
        int collabCount = collaborationRepository.countByIdeaId(idea.getId());
        return new IdeaResponseDto(
                idea.getId(), idea.getTitle(), preview,
                idea.getCategory().name(), idea.getGenre().name(), idea.getStatus().name(),
                idea.getCreator().getId(), idea.getCreator().getName(),
                idea.getCreatedAt(), idea.getUpdatedAt(),
                idea.getTotalReviews(), idea.getAvgRating(),
                null, null, truncated,
                idea.getViewCount(), 0, collabCount, idea.getWordCount(),
                idea.getCritiScore(), idea.getCritiScoreLabel()
        );
    }

    private ReviewResponseDto toReviewDto(Review review) {
        return new ReviewResponseDto(
                review.getId(),
                review.getRating(),
                review.getComment(),
                review.getIdea().getId(),
                review.getReviewer() != null ? review.getReviewer().getId() : null,
                review.getCreatedAt(),
                review.getUpdatedAt()
        );
    }
}
