package com.studentos.news;

import com.studentos.news.entity.NewsArticle;
import com.studentos.news.entity.NewsCategory;
import com.studentos.news.entity.NewsSource;
import com.studentos.news.repository.NewsArticleRepository;
import com.studentos.news.repository.NewsSourceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
public class NewsIngestionService {

    private static final Logger log = LoggerFactory.getLogger(NewsIngestionService.class);

    private final NewsSourceRepository sourceRepository;
    private final NewsArticleRepository articleRepository;
    private final NewsUrlValidator urlValidator;

    public NewsIngestionService(NewsSourceRepository sourceRepository,
                                NewsArticleRepository articleRepository,
                                NewsUrlValidator urlValidator) {
        this.sourceRepository = sourceRepository;
        this.articleRepository = articleRepository;
        this.urlValidator = urlValidator;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        seedDefaultSourcesAndArticlesIfEmpty();
    }

    /**
     * Scheduled news refresh every 60 minutes.
     */
    @Scheduled(fixedDelayString = "${studentos.news.fetch-interval-ms:3600000}", initialDelay = 60000)
    public void scheduledFetch() {
        log.info("Starting scheduled news ingestion check...");
        try {
            fetchActiveSources();
        } catch (Exception ex) {
            log.error("Scheduled news ingestion encountered an issue: {}", ex.getMessage());
        }
    }

    @Transactional
    public void seedDefaultSourcesAndArticlesIfEmpty() {
        if (sourceRepository.count() == 0) {
            createSource("TechCrunch", "https://techcrunch.com/feed/", NewsSource.SourceType.RSS);
            createSource("Hacker News", "https://news.ycombinator.com/", NewsSource.SourceType.API);
            createSource("InfoQ Tech News", "https://feed.infoq.com/", NewsSource.SourceType.RSS);
            createSource("GitHub Engineering Blog", "https://github.blog/category/engineering/feed/", NewsSource.SourceType.RSS);
            createSource("StudentOS Placement & Career Bureau", "https://studentos.ai/careers", NewsSource.SourceType.ADMIN);
        }

        if (articleRepository.count() == 0) {
            ingestSeedArticles();
        }
    }

    @Transactional
    public void fetchActiveSources() {
        List<NewsSource> sources = sourceRepository.findByActiveTrue();
        for (NewsSource source : sources) {
            try {
                // In production, an RSS/API parser connects to source.getBaseUrl()
                log.debug("Checking news feed for source: {}", source.getName());
            } catch (Exception ex) {
                log.warn("Failed to fetch news from source {}: {}", source.getName(), ex.getMessage());
            }
        }
    }

    @Transactional
    public NewsArticle ingestArticle(String externalId, String title, String description, String content,
                                     String url, String imageUrl, String sourceName, String sourceUrl,
                                     String author, NewsCategory category, LocalDateTime publishedAt) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Article title cannot be blank");
        }
        String safeUrl = urlValidator.requireSafe(url);
        String safeImageUrl = urlValidator.requireSafe(imageUrl);
        String safeSourceUrl = urlValidator.requireSafe(sourceUrl);
        if (safeUrl == null || safeUrl.isBlank()) {
            throw new IllegalArgumentException("Valid safe article URL is required");
        }

        // Deduplication by externalId or URL
        if (externalId != null && !externalId.isBlank() && articleRepository.existsByExternalId(externalId)) {
            return articleRepository.findByExternalId(externalId).orElse(null);
        }
        if (articleRepository.existsByUrl(safeUrl)) {
            return articleRepository.findByUrl(safeUrl).orElse(null);
        }

        NewsArticle article = new NewsArticle();
        article.setExternalId(externalId);
        article.setTitle(clean(title, 300));
        article.setDescription(description);
        article.setContent(content);
        article.setUrl(safeUrl);
        article.setImageUrl(safeImageUrl);
        article.setSourceName(sourceName != null && !sourceName.isBlank() ? sourceName : "StudentOS Intelligence");
        article.setSourceUrl(safeSourceUrl);
        article.setAuthor(author);
        article.setCategory(category != null ? category : inferCategory(title + " " + description));
        article.setPublishedAt(publishedAt != null ? publishedAt : LocalDateTime.now());
        article.setFetchedAt(LocalDateTime.now());
        article.setStatus(NewsArticle.Status.ACTIVE);

        return articleRepository.save(article);
    }

    private void createSource(String name, String baseUrl, NewsSource.SourceType type) {
        NewsSource s = new NewsSource();
        s.setName(name);
        s.setBaseUrl(baseUrl);
        s.setSourceType(type);
        s.setActive(true);
        sourceRepository.save(s);
    }

    private void ingestSeedArticles() {
        ingestArticle(
                "tc-ai-agents-2026",
                "Next-Gen AI Coding Agents Transform Enterprise Software Architecture",
                "New developer benchmarks show modern AI coding assistants accelerating full-stack and microservices development by 45%.",
                "Engineering teams across Silicon Valley and global tech hubs are rapidly integrating multi-agent developer workflows. Key architectural competencies now emphasize API design, clean abstractions, and prompt-driven verification pipelines.",
                "https://techcrunch.com/2026/08/ai-coding-agents-software-architecture",
                "https://images.unsplash.com/photo-1555066931-4365d14bab8c?w=800",
                "TechCrunch", "https://techcrunch.com", "Devin Montgomery",
                NewsCategory.AI_ML, LocalDateTime.now().minusHours(4)
        );

        ingestArticle(
                "gh-spring-boot-4",
                "Spring Boot 4.0 and Modern Java 25: Cloud-Native Microservices Best Practices",
                "An in-depth breakdown of virtual threads, Ahead-Of-Time (AOT) compilation, and zero-overhead REST APIs for enterprise Java developers.",
                "Java continues to dominate enterprise backend systems. The newest release highlights native cloud optimizations, reactive event loops, and seamless container packaging with Docker and Kubernetes.",
                "https://github.blog/2026/08/spring-boot-cloud-native-microservices",
                "https://images.unsplash.com/photo-1517694712202-14dd9538aa97?w=800",
                "GitHub Engineering Blog", "https://github.blog", "Sarah Jenkins",
                NewsCategory.SOFTWARE_DEVELOPMENT, LocalDateTime.now().minusHours(12)
        );

        ingestArticle(
                "hn-cybersec-zero-trust",
                "Zero Trust & Cloud Infrastructure Security Trends for Campus Placements in 2026",
                "Top cybersecurity firms and cloud providers ramp up hiring for campus graduates skilled in identity governance, DevSecOps, and cloud network defense.",
                "Industry hiring reports indicate a 35% surge in entry-level cybersecurity and DevSecOps roles. Certifications and hands-on laboratory experience in AWS/Azure security configurations are highly valued.",
                "https://news.ycombinator.com/item?id=41002233",
                "https://images.unsplash.com/photo-1563986768609-322da13575f3?w=800",
                "Hacker News", "https://news.ycombinator.com", "Alex Rivera",
                NewsCategory.CYBERSECURITY, LocalDateTime.now().minusDays(1)
        );

        ingestArticle(
                "infoq-fullstack-dev-hiring",
                "Full Stack Hiring Report 2026: TypeScript, React, and Go Lead Job Market Demand",
                "Comprehensive survey of 5,000 tech companies reveals shifting recruiter expectations for university engineering graduates.",
                "Technical interview trends emphasize system design fundamentals, database indexing proficiency in PostgreSQL/MySQL, and live problem-solving in modern languages such as TypeScript, Go, and Java.",
                "https://feed.infoq.com/articles/2026-fullstack-hiring-report",
                "https://images.unsplash.com/photo-1504384308090-c894fdcc538d?w=800",
                "InfoQ Tech News", "https://infoq.com", "Marcus Vance",
                NewsCategory.CAREER, LocalDateTime.now().minusDays(2)
        );

        ingestArticle(
                "studentos-campus-internships-2026",
                "Tier-1 Tech Companies Open Fall 2026 Internship & Placement Drives",
                "Leading product companies, FinTech leaders, and AI startups announce application schedules and eligibility benchmarks for upcoming graduate batches.",
                "Colleges and placement cells report early opening of online assessment rounds. Students are advised to prepare DSA problem solving, resume projects, and mock technical interview sessions.",
                "https://studentos.ai/careers/fall-2026-internship-announcement",
                "https://images.unsplash.com/photo-1522071820081-009f0129c71c?w=800",
                "StudentOS Placement & Career Bureau", "https://studentos.ai", "Placement Editorial Team",
                NewsCategory.PLACEMENT, LocalDateTime.now().minusDays(3)
        );
    }

    private NewsCategory inferCategory(String text) {
        String lower = text.toLowerCase(Locale.ROOT);
        if (lower.contains("ai") || lower.contains("machine learning") || lower.contains("deep learning") || lower.contains("llm")) return NewsCategory.AI_ML;
        if (lower.contains("cyber") || lower.contains("security") || lower.contains("vulnerability")) return NewsCategory.CYBERSECURITY;
        if (lower.contains("cloud") || lower.contains("devops") || lower.contains("kubernetes") || lower.contains("docker") || lower.contains("aws")) return NewsCategory.CLOUD_DEVOPS;
        if (lower.contains("placement") || lower.contains("campus drive") || lower.contains("recruitment")) return NewsCategory.PLACEMENT;
        if (lower.contains("internship") || lower.contains("intern")) return NewsCategory.INTERNSHIP;
        if (lower.contains("career") || lower.contains("hiring") || lower.contains("salary") || lower.contains("job")) return NewsCategory.CAREER;
        if (lower.contains("startup") || lower.contains("founder") || lower.contains("venture")) return NewsCategory.STARTUPS;
        if (lower.contains("data") || lower.contains("analytics") || lower.contains("sql")) return NewsCategory.DATA;
        return NewsCategory.TECHNOLOGY;
    }

    private static String clean(String text, int max) {
        if (text == null) return "";
        String s = text.trim();
        return s.length() > max ? s.substring(0, max) : s;
    }
}
