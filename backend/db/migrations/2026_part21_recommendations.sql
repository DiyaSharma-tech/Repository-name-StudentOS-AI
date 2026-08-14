-- ============================================================
-- STUDENTOS-AI — PART 21 RECOMMENDATIONS & PERSONALIZATION SCHEMA
-- ============================================================

CREATE TABLE IF NOT EXISTS `recommendations` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT UNSIGNED NOT NULL,
  `type` ENUM('OPPORTUNITY','SKILL','NEWS','COMMUNITY','LEARNING','INTERVIEW','RESUME','ACTION') NOT NULL,
  `target_type` VARCHAR(50) NOT NULL,
  `target_id` BIGINT NULL,
  `title` VARCHAR(255) NOT NULL,
  `subtitle` VARCHAR(255) NULL,
  `score` INT NOT NULL DEFAULT 80,
  `reason` VARCHAR(500) NOT NULL,
  `priority` ENUM('CRITICAL','HIGH','MEDIUM','LOW') NOT NULL DEFAULT 'MEDIUM',
  `status` ENUM('NEW','SEEN','CLICKED','SAVED','DISMISSED','COMPLETED','EXPIRED') NOT NULL DEFAULT 'NEW',
  `action_url` VARCHAR(255) NULL,
  `action_label` VARCHAR(50) NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `expires_at` DATETIME NULL,
  PRIMARY KEY (`id`),
  INDEX `idx_rec_user_status` (`user_id`, `status`),
  INDEX `idx_rec_user_type` (`user_id`, `type`),
  INDEX `idx_rec_expires` (`expires_at`),
  CONSTRAINT `fk_rec_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS `recommendation_feedback` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `recommendation_id` BIGINT NOT NULL,
  `user_id` BIGINT UNSIGNED NOT NULL,
  `feedback` ENUM('HELPFUL','NOT_HELPFUL') NOT NULL,
  `comment` VARCHAR(500) NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_rec_feedback_user` (`recommendation_id`, `user_id`),
  INDEX `idx_rec_fb_user` (`user_id`),
  CONSTRAINT `fk_rec_fb_rec` FOREIGN KEY (`recommendation_id`) REFERENCES `recommendations` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_rec_fb_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
);
