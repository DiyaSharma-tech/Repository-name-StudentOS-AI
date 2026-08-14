-- ============================================================
-- STUDENTOS-AI — PART 16 COMMUNITY SCHEMA MIGRATION
-- ============================================================

-- Add title, tags, and edited_at to community_posts if not existing
ALTER TABLE `community_posts`
  ADD COLUMN IF NOT EXISTS `title` VARCHAR(255) NULL AFTER `user_id`,
  ADD COLUMN IF NOT EXISTS `tags` JSON NULL AFTER `content`,
  ADD COLUMN IF NOT EXISTS `is_pinned` TINYINT(1) NOT NULL DEFAULT 0 AFTER `shared_post_id`,
  ADD COLUMN IF NOT EXISTS `view_count` INT NOT NULL DEFAULT 0 AFTER `is_pinned`,
  ADD COLUMN IF NOT EXISTS `edited_at` DATETIME NULL AFTER `updated_at`;

-- Question & Answers Table
CREATE TABLE IF NOT EXISTS `post_answers` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `post_id` BIGINT NOT NULL,
  `user_id` BIGINT UNSIGNED NOT NULL,
  `content` TEXT COLLATE utf8mb4_unicode_ci NOT NULL,
  `is_accepted` TINYINT(1) NOT NULL DEFAULT 0,
  `status` ENUM('ACTIVE', 'HIDDEN', 'REMOVED') NOT NULL DEFAULT 'ACTIVE',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` DATETIME DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_post_answers_post` (`post_id`),
  KEY `idx_post_answers_user` (`user_id`),
  KEY `idx_post_answers_accepted` (`post_id`, `is_accepted`),
  CONSTRAINT `fk_post_answers_post` FOREIGN KEY (`post_id`) REFERENCES `community_posts` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_post_answers_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Additional indexes for performance
CREATE INDEX IF NOT EXISTS `idx_community_members_role` ON `community_members` (`community_id`, `role`);
CREATE INDEX IF NOT EXISTS `idx_community_posts_feed` ON `community_posts` (`community_id`, `created_at`);
