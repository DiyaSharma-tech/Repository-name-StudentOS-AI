-- PART 15: NEWS & CAREER INTELLIGENCE SCHEMA MIGRATION
-- Idempotent table definitions for news sources, articles, saved news, and read history

CREATE TABLE IF NOT EXISTS news_sources (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    base_url VARCHAR(500) NOT NULL,
    source_type VARCHAR(30) NOT NULL DEFAULT 'RSS',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_news_source_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS news_articles (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    external_id VARCHAR(255) NULL,
    title VARCHAR(300) NOT NULL,
    description TEXT NULL,
    content MEDIUMTEXT NULL,
    summary TEXT NULL,
    url VARCHAR(750) NOT NULL,
    image_url VARCHAR(750) NULL,
    source_id BIGINT UNSIGNED NULL,
    source_name VARCHAR(120) NOT NULL,
    source_url VARCHAR(500) NULL,
    author VARCHAR(150) NULL,
    category VARCHAR(50) NOT NULL DEFAULT 'TECHNOLOGY',
    published_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fetched_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    language VARCHAR(10) NOT NULL DEFAULT 'en',
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    view_count INT UNSIGNED NOT NULL DEFAULT 0,
    save_count INT UNSIGNED NOT NULL DEFAULT 0,
    share_count INT UNSIGNED NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_news_category (category),
    INDEX idx_news_published_at (published_at),
    INDEX idx_news_status (status),
    INDEX idx_news_source_id (source_id),
    INDEX idx_news_external_id (external_id),
    CONSTRAINT fk_news_source FOREIGN KEY (source_id) REFERENCES news_sources(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS saved_news (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNSIGNED NOT NULL,
    news_article_id BIGINT UNSIGNED NOT NULL,
    saved_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_saved_news (user_id, news_article_id),
    INDEX idx_saved_news_user (user_id),
    INDEX idx_saved_news_article (news_article_id),
    CONSTRAINT fk_saved_news_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_saved_news_article FOREIGN KEY (news_article_id) REFERENCES news_articles(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS news_read_history (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNSIGNED NOT NULL,
    news_article_id BIGINT UNSIGNED NOT NULL,
    read_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_read_news (user_id, news_article_id),
    INDEX idx_news_read_user (user_id),
    INDEX idx_news_read_article (news_article_id),
    CONSTRAINT fk_news_read_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_news_read_article FOREIGN KEY (news_article_id) REFERENCES news_articles(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
