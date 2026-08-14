-- ============================================================
-- STUDENTOS-AI — PART 19 SECURITY & AUTHENTICATION SCHEMA MIGRATION
-- ============================================================

CREATE TABLE IF NOT EXISTS `password_reset_tokens` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT UNSIGNED NOT NULL,
  `token_hash` VARCHAR(64) NOT NULL,
  `expires_at` DATETIME NOT NULL,
  `used_at` DATETIME NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pwd_reset_hash` (`token_hash`),
  INDEX `idx_pwd_reset_user` (`user_id`),
  INDEX `idx_pwd_reset_expires` (`expires_at`),
  CONSTRAINT `fk_pwd_reset_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
);
