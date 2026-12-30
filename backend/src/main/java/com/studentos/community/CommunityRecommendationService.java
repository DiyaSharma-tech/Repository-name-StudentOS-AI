package com.studentos.community;

import com.studentos.community.dto.CommunityDTO;
import com.studentos.community.dto.CommunityRecommendationDTO;
import com.studentos.community.entity.Community;
import com.studentos.community.entity.CommunityMember;
import com.studentos.community.repository.CommunityMemberRepository;
import com.studentos.community.repository.CommunityPostRepository;
import com.studentos.community.repository.CommunityRepository;
import com.studentos.profile.ProfileRepository;
import com.studentos.profile.StudentProfile;
import com.studentos.resume.Resume;
import com.studentos.resume.ResumeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class CommunityRecommendationService {

    private final CommunityRepository communityRepository;
    private final CommunityMemberRepository memberRepository;
    private final CommunityPostRepository postRepository;
    private final ProfileRepository profileRepository;
    private final ResumeRepository resumeRepository;

    public CommunityRecommendationService(CommunityRepository communityRepository,
                                          CommunityMemberRepository memberRepository,
                                          CommunityPostRepository postRepository,
                                          ProfileRepository profileRepository,
                                          ResumeRepository resumeRepository) {
        this.communityRepository = communityRepository;
        this.memberRepository = memberRepository;
        this.postRepository = postRepository;
        this.profileRepository = profileRepository;
        this.resumeRepository = resumeRepository;
    }

    @Transactional(readOnly = true)
    public List<CommunityRecommendationDTO> recommend(Long userId, int limit) {
        int boundedLimit = Math.min(Math.max(1, limit), 50);

        List<Community> allCommunities = communityRepository.findAll().stream()
                .filter(c -> c.getStatus() == Community.Status.ACTIVE)
                .toList();

        if (allCommunities.isEmpty()) {
            return Collections.emptyList();
        }

        StudentProfile profile = (userId != null) ? profileRepository.findByUserId(userId).orElse(null) : null;
        List<Resume> resumes = (userId != null) ? resumeRepository.findByUserIdOrderByUpdatedAtDesc(userId) : Collections.emptyList();

        Set<String> skills = new HashSet<>();
        Set<String> interests = new HashSet<>();
        String careerGoal = "";

        if (profile != null) {
            if (profile.getSkills() != null) {
                profile.getSkills().stream().filter(s -> s != null && !s.isBlank())
                        .map(s -> s.trim().toLowerCase(Locale.ROOT)).forEach(skills::add);
            }
            if (profile.getInterests() != null) {
                profile.getInterests().stream().filter(i -> i != null && !i.isBlank())
                        .map(i -> i.trim().toLowerCase(Locale.ROOT)).forEach(interests::add);
            }
            if (profile.getCareerGoal() != null) {
                careerGoal = profile.getCareerGoal().trim().toLowerCase(Locale.ROOT);
            }
        }

        for (Resume r : resumes) {
            if (r.getCareerObjective() != null && careerGoal.isBlank()) {
                careerGoal = r.getCareerObjective().trim().toLowerCase(Locale.ROOT);
            }
        }

        Set<Long> joinedIds = (userId != null)
                ? memberRepository.findByUserIdAndStatus(userId, CommunityMember.Status.ACTIVE).stream()
                    .map(CommunityMember::getCommunityId).collect(Collectors.toSet())
                : Collections.emptySet();

        String finalGoal = careerGoal;
        Map<Long, Long> memberCounts = countMap(
                memberRepository.countMembersByCommunity(CommunityMember.Status.ACTIVE));
        Map<Long, Long> postCounts = countMap(postRepository.countVisiblePostsByCommunity());
        List<CommunityRecommendationDTO> list = new ArrayList<>();

        for (Community c : allCommunities) {
            boolean isMember = joinedIds.contains(c.getId());
            RelevanceResult rel = calculateRelevance(c, skills, interests, finalGoal);
            long memberCount = memberCounts.getOrDefault(c.getId(), 0L);
            long postCount = postCounts.getOrDefault(c.getId(), 0L);

            CommunityDTO dto = new CommunityDTO(
                    c.getId(), c.getName(), c.getDescription(), c.getCategory(), c.getVisibility(),
                    c.getStatus(), memberCount, postCount, c.getRules(), isMember,
                    isMember ? CommunityMember.Role.MEMBER : null, c.getCreatedAt()
            );

            list.add(new CommunityRecommendationDTO(dto, rel.score(), rel.reason(), rel.matchingSkills()));
        }

        list.sort((o1, o2) -> Integer.compare(o2.relevanceScore(), o1.relevanceScore()));
        return list.stream().limit(boundedLimit).toList();
    }

    private static Map<Long, Long> countMap(List<Object[]> rows) {
        Map<Long, Long> counts = new HashMap<>();
        for (Object[] row : rows) {
            if (row[0] instanceof Number communityId && row[1] instanceof Number count) {
                counts.put(communityId.longValue(), count.longValue());
            }
        }
        return counts;
    }

    public RelevanceResult calculateRelevance(Community c, Set<String> skills, Set<String> interests, String careerGoal) {
        String text = (c.getName() + " " + (c.getDescription() != null ? c.getDescription() : "")).toLowerCase(Locale.ROOT);

        int careerScore = 0;
        String careerReason = null;
        if (!careerGoal.isBlank() && (text.contains(careerGoal) || matchesCategory(c.getCategory(), careerGoal))) {
            careerScore = 35;
            careerReason = "Aligns with your career aspiration in " + capitalize(careerGoal);
        }

        List<String> matchingSkills = new ArrayList<>();
        for (String s : skills) {
            if (s.length() > 2 && text.contains(s)) {
                matchingSkills.add(s);
            }
        }
        int skillScore = Math.min(30, matchingSkills.size() * 10);

        int interestScore = 0;
        for (String i : interests) {
            if (i.length() > 2 && text.contains(i)) {
                interestScore = 20;
                break;
            }
        }

        int baseline = 15;
        int totalScore = Math.min(100, Math.max(20, careerScore + skillScore + interestScore + baseline));

        String reason;
        if (careerReason != null && !matchingSkills.isEmpty()) {
            reason = careerReason + " and covers your key skills (" + String.join(", ", matchingSkills.subList(0, Math.min(3, matchingSkills.size()))) + ")";
        } else if (careerReason != null) {
            reason = careerReason;
        } else if (!matchingSkills.isEmpty()) {
            reason = "Focuses on technologies you know: " + String.join(", ", matchingSkills.subList(0, Math.min(3, matchingSkills.size())));
        } else if (interestScore > 0) {
            reason = "Matches your declared learning interest in " + c.getCategory().name().replace("_", " ");
        } else {
            reason = "Popular learning community in " + c.getCategory().name().replace("_", " ");
        }

        return new RelevanceResult(totalScore, reason, matchingSkills);
    }

    private boolean matchesCategory(Community.Category category, String goal) {
        return switch (category) {
            case AI -> goal.contains("ai") || goal.contains("machine learning") || goal.contains("data");
            case CODING, TECHNOLOGY -> goal.contains("software") || goal.contains("engineer") || goal.contains("developer") || goal.contains("programmer");
            case DATA_SCIENCE -> goal.contains("data") || goal.contains("analytics");
            case CAREER, PLACEMENT -> true;
            default -> false;
        };
    }

    private static String capitalize(String str) {
        if (str == null || str.isBlank()) return "";
        return Character.toUpperCase(str.charAt(0)) + str.substring(1);
    }

    public record RelevanceResult(int score, String reason, List<String> matchingSkills) {}
}
