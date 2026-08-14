-- ============================================================
-- STUDENTOS-AI — PART 17 AI ASSISTANT SCHEMA MIGRATION
-- ============================================================

-- Add status to ai_conversations if missing
ALTER TABLE `ai_conversations`
  ADD COLUMN IF NOT EXISTS `status` ENUM('ACTIVE', 'ARCHIVED') NOT NULL DEFAULT 'ACTIVE' AFTER `context_type`;

-- Add metadata column to ai_messages if missing
ALTER TABLE `ai_messages`
  ADD COLUMN IF NOT EXISTS `metadata` JSON NULL AFTER `content`;

-- AI Message Feedback Table
CREATE TABLE IF NOT EXISTS `ai_feedback` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `message_id` BIGINT NOT NULL,
  `user_id` BIGINT UNSIGNED NOT NULL,
  `rating` ENUM('THUMBS_UP', 'THUMBS_DOWN') NOT NULL,
  `comment` VARCHAR(1000) NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ai_feedback_message_user` (`message_id`, `user_id`),
  KEY `idx_ai_feedback_user` (`user_id`),
  CONSTRAINT `fk_ai_feedback_message` FOREIGN KEY (`message_id`) REFERENCES `ai_messages` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_ai_feedback_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Action Confirmation Audit Table for Consequential Actions
CREATE TABLE IF NOT EXISTS `ai_action_logs` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT UNSIGNED NOT NULL,
  `conversation_id` BIGINT NULL,
  `action_type` VARCHAR(60) NOT NULL,
  `action_payload` JSON NOT NULL,
  `status` ENUM('PENDING', 'CONFIRMED', 'REJECTED', 'EXECUTED', 'FAILED') NOT NULL DEFAULT 'CONFIRMED',
  `result_summary` VARCHAR(500) NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_ai_action_logs_user` (`user_id`),
  KEY `idx_ai_action_logs_created` (`created_at`),
  CONSTRAINT `fk_ai_action_logs_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
