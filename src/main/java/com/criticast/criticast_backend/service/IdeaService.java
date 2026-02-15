package com.criticast.criticast_backend.service;

import com.criticast.criticast_backend.dto.ReviewSummaryDto;
import com.criticast.criticast_backend.entity.Idea;
import com.criticast.criticast_backend.entity.User;
import com.criticast.criticast_backend.entity.enums.IdeaGenre;
import com.criticast.criticast_backend.entity.enums.IdeaStatus;
import com.criticast.criticast_backend.repository.IdeaRepository;
import com.criticast.criticast_backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class IdeaService {

    @Autowired
    private IdeaRepository ideaRepository;

    @Autowired
    private UserRepository userRepository;

    public Idea createIdea(String title, String description, String genre, Long creatorId) {
        User creator = userRepository.findById(creatorId)
                .orElseThrow(() -> new com.criticast.criticast_backend.exception.NotFoundException("Creator not found"));

        Idea idea = new Idea();
        idea.setTitle(title);
        idea.setDescription(description);
        idea.setGenre(parseGenreOrDefault(genre));;
        idea.setCreator(creator);

        return ideaRepository.save(idea);
    }
    private IdeaGenre parseGenreOrDefault(String genre) {
        if (genre == null || genre.isBlank()) return IdeaGenre.OTHER;
        try {
            return IdeaGenre.valueOf(genre.trim().toUpperCase().replace("-", "_").replace(" ", "_"));
        } catch (IllegalArgumentException e) {
            return IdeaGenre.OTHER;
        }
    }

    public Page<Idea> getIdeasByGenre(IdeaGenre genre, int page, int size) {
        if (page < 0) page = 0;
        if (size <= 0) size = 10;

        Pageable pageable = PageRequest.of(page, size);
        return ideaRepository.findByGenre(genre, pageable);
    }

    public ReviewSummaryDto getReviewSummary(Long ideaId) {
        Idea idea = ideaRepository.findById(ideaId)
                .orElseThrow(() -> new com.criticast.criticast_backend.exception.NotFoundException("Idea not found"));

        return new ReviewSummaryDto(
                idea.getId(),
                idea.getTotalReviews(),
                idea.getAvgRating()
        );
    }

    public Page<Idea> getTopIdeas(int page, int size) {

        if (page < 0) page = 0;
        if (size <= 0) size = 10;

        Pageable pageable = PageRequest.of(page, size);

        return ideaRepository
                .findAllByStatusOrderByAvgRatingDescTotalReviewsDescCreatedAtDesc(
                        IdeaStatus.PUBLISHED,
                        pageable
                );
    }

    public Idea getIdeaById(Long ideaId) {
        return ideaRepository.findWithCreatorById(ideaId)
                .orElseThrow(() -> new com.criticast.criticast_backend.exception.NotFoundException("Idea not found"));
    }
}
