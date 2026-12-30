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

SET @has_history_timeline = (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE()
    AND table_name = 'opportunity_application_history'
    AND index_name = 'idx_app_history_application_changed_at'
);
SET @sql_history_timeline = IF(
  @has_history_timeline = 0,
  'CREATE INDEX idx_app_history_application_changed_at ON opportunity_application_history (application_id, changed_at)',
  'SELECT 1'
);
PREPARE stmt_history_timeline FROM @sql_history_timeline;
EXECUTE stmt_history_timeline;
DEALLOCATE PREPARE stmt_history_timeline;

-- Remove indexes made redundant by the new left-prefix composite indexes.
SET @has_saved_user_only = (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE()
    AND table_name = 'saved_opportunities'
    AND index_name = 'idx_saved_opportunities_user'
);
SET @sql_drop_saved_user_only = IF(
  @has_saved_user_only > 0,
  'DROP INDEX idx_saved_opportunities_user ON saved_opportunities',
  'SELECT 1'
);
PREPARE stmt_drop_saved_user_only FROM @sql_drop_saved_user_only;
EXECUTE stmt_drop_saved_user_only;
DEALLOCATE PREPARE stmt_drop_saved_user_only;

SET @has_app_user_only = (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE()
    AND table_name = 'opportunity_applications'
    AND index_name = 'idx_opportunity_applications_user'
);
SET @sql_drop_app_user_only = IF(
  @has_app_user_only > 0,
  'DROP INDEX idx_opportunity_applications_user ON opportunity_applications',
  'SELECT 1'
);
PREPARE stmt_drop_app_user_only FROM @sql_drop_app_user_only;
EXECUTE stmt_drop_app_user_only;
DEALLOCATE PREPARE stmt_drop_app_user_only;

SET @has_app_opp_only = (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE()
    AND table_name = 'opportunity_applications'
    AND index_name = 'idx_opportunity_applications_opportunity'
);
SET @sql_drop_app_opp_only = IF(
  @has_app_opp_only > 0,
  'DROP INDEX idx_opportunity_applications_opportunity ON opportunity_applications',
  'SELECT 1'
);
PREPARE stmt_drop_app_opp_only FROM @sql_drop_app_opp_only;
EXECUTE stmt_drop_app_opp_only;
DEALLOCATE PREPARE stmt_drop_app_opp_only;

SET @has_history_application_only = (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE()
    AND table_name = 'opportunity_application_history'
    AND index_name = 'idx_opp_app_history_application'
);
SET @sql_drop_history_application_only = IF(
  @has_history_application_only > 0,
  'DROP INDEX idx_opp_app_history_application ON opportunity_application_history',
  'SELECT 1'
);
PREPARE stmt_drop_history_application_only FROM @sql_drop_history_application_only;
EXECUTE stmt_drop_history_application_only;
DEALLOCATE PREPARE stmt_drop_history_application_only;
