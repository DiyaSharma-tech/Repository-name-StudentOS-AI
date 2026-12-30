-- Part 28: indexes for student saved-opportunity and application timelines.
-- Idempotent: safe to re-run on existing installations.

SET @has_saved_timeline = (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE()
    AND table_name = 'saved_opportunities'
    AND index_name = 'idx_saved_user_saved_at'
);
SET @sql_saved_timeline = IF(
  @has_saved_timeline = 0,
  'CREATE INDEX idx_saved_user_saved_at ON saved_opportunities (user_id, saved_at)',
  'SELECT 1'
);
PREPARE stmt_saved_timeline FROM @sql_saved_timeline;
EXECUTE stmt_saved_timeline;
DEALLOCATE PREPARE stmt_saved_timeline;

SET @has_app_user_timeline = (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE()
    AND table_name = 'opportunity_applications'
    AND index_name = 'idx_app_user_applied_at'
);
SET @sql_app_user_timeline = IF(
  @has_app_user_timeline = 0,
  'CREATE INDEX idx_app_user_applied_at ON opportunity_applications (user_id, applied_at)',
  'SELECT 1'
);
PREPARE stmt_app_user_timeline FROM @sql_app_user_timeline;
EXECUTE stmt_app_user_timeline;
DEALLOCATE PREPARE stmt_app_user_timeline;

SET @has_app_opp_timeline = (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE()
    AND table_name = 'opportunity_applications'
    AND index_name = 'idx_app_opp_applied_at'
);
SET @sql_app_opp_timeline = IF(
  @has_app_opp_timeline = 0,
  'CREATE INDEX idx_app_opp_applied_at ON opportunity_applications (opportunity_id, applied_at)',
  'SELECT 1'
);
PREPARE stmt_app_opp_timeline FROM @sql_app_opp_timeline;
EXECUTE stmt_app_opp_timeline;
DEALLOCATE PREPARE stmt_app_opp_timeline;

SET @has_app_user_status_timeline = (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE()
    AND table_name = 'opportunity_applications'
    AND index_name = 'idx_app_user_status_applied_at'
);
SET @sql_app_user_status_timeline = IF(
  @has_app_user_status_timeline = 0,
  'CREATE INDEX idx_app_user_status_applied_at ON opportunity_applications (user_id, status, applied_at)',
  'SELECT 1'
);
PREPARE stmt_app_user_status_timeline FROM @sql_app_user_status_timeline;
EXECUTE stmt_app_user_status_timeline;
DEALLOCATE PREPARE stmt_app_user_status_timeline;

SET @has_app_opp_status_timeline = (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE()
    AND table_name = 'opportunity_applications'
    AND index_name = 'idx_app_opp_status_applied_at'
);
SET @sql_app_opp_status_timeline = IF(
  @has_app_opp_status_timeline = 0,
  'CREATE INDEX idx_app_opp_status_applied_at ON opportunity_applications (opportunity_id, status, applied_at)',
  'SELECT 1'
);
PREPARE stmt_app_opp_status_timeline FROM @sql_app_opp_status_timeline;
EXECUTE stmt_app_opp_status_timeline;
DEALLOCATE PREPARE stmt_app_opp_status_timeline;
