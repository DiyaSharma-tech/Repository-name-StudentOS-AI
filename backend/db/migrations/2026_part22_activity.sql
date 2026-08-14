-- ============================================================
-- STUDENTOS-AI — PART 22 ACTIVITY & EVENT TRACKING SCHEMA
-- ============================================================

CREATE TABLE IF NOT EXISTS `activity_events` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT UNSIGNED NOT NULL,
  `event_type` VARCHAR(60) NOT NULL,
  `entity_type` VARCHAR(50) NOT NULL,
  `entity_id` BIGINT NULL,
  `title` VARCHAR(255) NULL,
  `metadata` VARCHAR(1000) NULL,
  `ip_address` VARCHAR(45) NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  INDEX `idx_act_user_created` (`user_id`, `created_at` DESC),
  INDEX `idx_act_type_created` (`event_type`, `created_at` DESC),
  INDEX `idx_act_entity` (`entity_type`, `entity_id`),
  INDEX `idx_act_created` (`created_at` DESC),
  CONSTRAINT `fk_act_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
);
