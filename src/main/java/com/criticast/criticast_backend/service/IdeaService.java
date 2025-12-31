package com.criticast.criticast_backend.service;

import com.criticast.criticast_backend.entity.Idea;
import com.criticast.criticast_backend.entity.User;
import com.criticast.criticast_backend.repository.IdeaRepository;
import com.criticast.criticast_backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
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
                .orElseThrow(() -> new RuntimeException("Creator not found"));

        Idea idea = new Idea();
        idea.setTitle(title);
        idea.setDescription(description);
        idea.setGenre(genre);
        idea.setCreator(creator);

        return ideaRepository.save(idea);
    }

    public List<Idea> getIdeasByGenre(String genre) {
        return ideaRepository.findByGenre(genre);
    }
}
