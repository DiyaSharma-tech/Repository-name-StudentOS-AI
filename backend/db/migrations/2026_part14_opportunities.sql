-- Part 14 migration: Opportunities Marketplace Enhancements & Application Tracking
-- Idempotent: safe to re-run.

SET @has_resume_id = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='opportunity_applications' AND column_name='resume_id');
SET @sql_resume = IF(@has_resume_id=0, 'ALTER TABLE opportunity_applications ADD COLUMN resume_id BIGINT UNSIGNED NULL AFTER opportunity_id', 'SELECT 1');
PREPARE stmt_resume FROM @sql_resume; EXECUTE stmt_resume; DEALLOCATE PREPARE stmt_resume;

SET @has_cover_letter = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='opportunity_applications' AND column_name='cover_letter');
SET @sql_cover = IF(@has_cover_letter=0, 'ALTER TABLE opportunity_applications ADD COLUMN cover_letter TEXT NULL AFTER notes', 'SELECT 1');
PREPARE stmt_cover FROM @sql_cover; EXECUTE stmt_cover; DEALLOCATE PREPARE stmt_cover;

SET @has_reviewed_at = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='opportunity_applications' AND column_name='reviewed_at');
SET @sql_reviewed = IF(@has_reviewed_at=0, 'ALTER TABLE opportunity_applications ADD COLUMN reviewed_at TIMESTAMP NULL AFTER cover_letter', 'SELECT 1');
PREPARE stmt_reviewed FROM @sql_reviewed; EXECUTE stmt_reviewed; DEALLOCATE PREPARE stmt_reviewed;

SET @has_withdrawn_at = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='opportunity_applications' AND column_name='withdrawn_at');
SET @sql_withdrawn = IF(@has_withdrawn_at=0, 'ALTER TABLE opportunity_applications ADD COLUMN withdrawn_at TIMESTAMP NULL AFTER reviewed_at', 'SELECT 1');
PREPARE stmt_withdrawn FROM @sql_withdrawn; EXECUTE stmt_withdrawn; DEALLOCATE PREPARE stmt_withdrawn;
