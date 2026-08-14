-- ============================================================
-- STUDENTOS-AI — PART 23 NOTIFICATION & COMMUNICATION SCHEMA
-- ============================================================

CREATE TABLE IF NOT EXISTS `app_notifications` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT UNSIGNED NOT NULL,
  `type` VARCHAR(50) NOT NULL,
  `title` VARCHAR(255) NOT NULL,
  `message` TEXT NOT NULL,
  `priority` ENUM('LOW','NORMAL','HIGH','URGENT') NOT NULL DEFAULT 'NORMAL',
  `entity_type` VARCHAR(50) NULL,
  `entity_id` BIGINT NULL,
  `action_url` VARCHAR(255) NULL,
  `is_read` BOOLEAN NOT NULL DEFAULT FALSE,
  `read_at` DATETIME NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `expires_at` DATETIME NULL,
  PRIMARY KEY (`id`),
  INDEX `idx_app_notif_user_read` (`user_id`, `is_read`, `created_at` DESC),
  INDEX `idx_app_notif_user_type` (`user_id`, `type`),
  INDEX `idx_app_notif_created` (`created_at` DESC),
  CONSTRAINT `fk_app_notif_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS `notification_preferences` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT UNSIGNED NOT NULL,
  `opportunity_enabled` BOOLEAN NOT NULL DEFAULT TRUE,
  `application_enabled` BOOLEAN NOT NULL DEFAULT TRUE,
  `news_enabled` BOOLEAN NOT NULL DEFAULT TRUE,
  `community_enabled` BOOLEAN NOT NULL DEFAULT TRUE,
  `recommendation_enabled` BOOLEAN NOT NULL DEFAULT TRUE,
  `ai_enabled` BOOLEAN NOT NULL DEFAULT TRUE,
  `email_enabled` BOOLEAN NOT NULL DEFAULT TRUE,
  `push_enabled` BOOLEAN NOT NULL DEFAULT FALSE,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_notif_pref_user` (`user_id`),
  CONSTRAINT `fk_notif_pref_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
);
