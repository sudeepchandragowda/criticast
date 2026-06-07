package com.criticast.criticast_backend.service;

import com.criticast.criticast_backend.entity.AiUsage;
import com.criticast.criticast_backend.exception.BadRequestException;
import com.criticast.criticast_backend.repository.AiUsageRepository;
import com.criticast.criticast_backend.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AiUsageService {

    public static final Map<String, Integer> DAILY_LIMITS = Map.of(
        "STORY_CHAT",            20,
        "AI_CRITIC",              5,
        "AI_POLISH",             10,
        "VISUAL_PITCH",           3,
        "AI_INSIGHTS",            3,
        "CHARACTER_EXTRACT",      3,
        "PRE_PUBLISH_REVIEW",     3,
        "PITCH_BUILDER",          5
    );

    private final AiUsageRepository usageRepo;
    private final UserRepository    userRepo;

    public AiUsageService(AiUsageRepository usageRepo, UserRepository userRepo) {
        this.usageRepo = usageRepo;
        this.userRepo  = userRepo;
    }

    @Transactional
    public void checkAndIncrement(String email, String feature) {
        int limit = DAILY_LIMITS.getOrDefault(feature, Integer.MAX_VALUE);
        Long userId = userRepo.findByEmail(email)
                .orElseThrow(() -> new BadRequestException("User not found"))
                .getId();

        LocalDate today = LocalDate.now();
        AiUsage usage = usageRepo.findByUserIdAndFeatureAndUsageDate(userId, feature, today)
                .orElseGet(() -> usageRepo.save(new AiUsage(userId, feature, today)));

        if (usage.getCount() >= limit) {
            throw new BadRequestException(
                "Daily limit reached for " + feature + ". You've used " + limit + "/" + limit + " today. Resets at midnight.");
        }
        usage.setCount(usage.getCount() + 1);
        usageRepo.save(usage);
    }

    public Map<String, Map<String, Integer>> getUsage(String email) {
        Long userId = userRepo.findByEmail(email)
                .orElseThrow(() -> new BadRequestException("User not found"))
                .getId();

        List<AiUsage> todayUsage = usageRepo.findByUserIdAndUsageDate(userId, LocalDate.now());
        Map<String, Integer> usedMap = new java.util.HashMap<>();
        for (AiUsage u : todayUsage) usedMap.put(u.getFeature(), u.getCount());

        Map<String, Map<String, Integer>> result = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> e : DAILY_LIMITS.entrySet()) {
            result.put(e.getKey(), Map.of(
                "used",  usedMap.getOrDefault(e.getKey(), 0),
                "limit", e.getValue()
            ));
        }
        return result;
    }
}
