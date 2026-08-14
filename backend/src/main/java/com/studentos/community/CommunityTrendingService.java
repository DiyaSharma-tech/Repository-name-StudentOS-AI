package com.studentos.community;

import com.studentos.community.dto.PostDTO;
import com.studentos.community.dto.TrendingPostDTO;
import com.studentos.community.entity.CommunityPost;
import com.studentos.community.repository.CommunityPostRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
public class CommunityTrendingService {

    private final CommunityPostRepository postRepository;
    private final CommunityService communityService;

    public CommunityTrendingService(CommunityPostRepository postRepository,
                                    CommunityService communityService) {
        this.postRepository = postRepository;
        this.communityService = communityService;
    }

    @Transactional(readOnly = true)
    public List<TrendingPostDTO> getTrending(Long userId, int limit) {
        int boundedLimit = Math.min(Math.max(1, limit), 50);

        List<CommunityPost> candidates = postRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(0, 100)).getContent();
        if (candidates.isEmpty()) {
            return Collections.emptyList();
        }

        LocalDateTime now = LocalDateTime.now();
        List<TrendingPostDTO> list = new ArrayList<>();

        for (CommunityPost p : candidates) {
            if (p.getDeletedAt() != null) continue;
            if (!communityService.postVisible(userId, p)) continue;

            PostDTO dto = communityService.buildPostDto(userId, p);
            double raw = (dto.likeCount() * 2.0) + (dto.commentCount() * 3.0) + (dto.answerCount() * 4.0) + (dto.viewCount() * 0.5) + 5.0;

            LocalDateTime created = (p.getCreatedAt() != null) ? p.getCreatedAt() : now;
            long hoursOld = Math.max(0, Duration.between(created, now).toHours());
            double daysOld = hoursOld / 24.0;
            double decay = 1.0 / (1.0 + (0.15 * daysOld));
            double score = Math.round(raw * decay * 100.0) / 100.0;

            list.add(new TrendingPostDTO(dto, score));
        }

        list.sort((o1, o2) -> Double.compare(o2.trendingScore(), o1.trendingScore()));
        return list.stream().limit(boundedLimit).toList();
    }
}
