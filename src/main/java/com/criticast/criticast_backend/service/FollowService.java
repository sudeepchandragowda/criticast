package com.criticast.criticast_backend.service;

import com.criticast.criticast_backend.entity.Follow;
import com.criticast.criticast_backend.entity.User;
import com.criticast.criticast_backend.entity.enums.NotificationType;
import com.criticast.criticast_backend.exception.BadRequestException;
import com.criticast.criticast_backend.exception.NotFoundException;
import com.criticast.criticast_backend.repository.FollowRepository;
import com.criticast.criticast_backend.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FollowService {

    private final FollowRepository followRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public FollowService(FollowRepository followRepository,
                         UserRepository userRepository,
                         NotificationService notificationService) {
        this.followRepository = followRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public void follow(Long creatorId, String followerEmail) {
        User follower = getUser(followerEmail);
        User creator = userRepository.findById(creatorId)
                .orElseThrow(() -> new NotFoundException("User not found"));

        if (follower.getId().equals(creatorId)) {
            throw new BadRequestException("You cannot follow yourself");
        }
        if (followRepository.existsByFollowerIdAndCreatorId(follower.getId(), creatorId)) {
            throw new BadRequestException("You are already following this user");
        }

        Follow follow = new Follow();
        follow.setFollower(follower);
        follow.setCreator(creator);
        followRepository.save(follow);

        notificationService.create(
                creator,
                NotificationType.FOLLOWED,
                follower.getName() + " started following you.",
                null,
                follower.getId()
        );
    }

    @Transactional
    public void unfollow(Long creatorId, String followerEmail) {
        User follower = getUser(followerEmail);
        Follow follow = followRepository.findByFollowerIdAndCreatorId(follower.getId(), creatorId)
                .orElseThrow(() -> new NotFoundException("You are not following this user"));
        followRepository.delete(follow);
    }

    @Transactional(readOnly = true)
    public boolean isFollowing(Long creatorId, String followerEmail) {
        User follower = getUser(followerEmail);
        return followRepository.existsByFollowerIdAndCreatorId(follower.getId(), creatorId);
    }

    private User getUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("User not found"));
    }
}
