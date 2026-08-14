SET @has_user_id = (SELECT COUNT(*) FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'interview_scores' AND column_name = 'user_id');
SET @sql = IF(@has_user_id = 0,
  'ALTER TABLE interview_scores
     ADD COLUMN user_id BIGINT UNSIGNED NULL AFTER interview_id,
     ADD COLUMN interview_type ENUM(''TECHNICAL'',''HR'',''BEHAVIORAL'',''CODING'',''MIXED'') NULL AFTER user_id,
     ADD COLUMN topic VARCHAR(120) NULL AFTER interview_type,
     ADD COLUMN roadmap_id BIGINT UNSIGNED NULL AFTER topic,
     ADD COLUMN completed_at DATETIME NULL AFTER readiness_score',
  'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @has_idx = (SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'interview_scores' AND index_name = 'idx_scores_user_completed');
SET @sql2 = IF(@has_idx = 0,
  'ALTER TABLE interview_scores ADD INDEX idx_scores_user_completed (user_id, completed_at)',
  'SELECT 1');
PREPARE stmt2 FROM @sql2;
EXECUTE stmt2;
DEALLOCATE PREPARE stmt2;
