-- ============================================================
-- STUDENTOS-AI — PART 18 ADMIN SCHEMA MIGRATION
-- ============================================================

-- Ensure audit log indexes for fast filtering
ALTER TABLE `audit_logs`
  ADD INDEX IF NOT EXISTS `idx_audit_action` (`action`),
  ADD INDEX IF NOT EXISTS `idx_audit_actor` (`actor_id`),
  ADD INDEX IF NOT EXISTS `idx_audit_created` (`created_at`);

-- Ensure reports indexes
ALTER TABLE `reports`
  ADD INDEX IF NOT EXISTS `idx_reports_status` (`status`),
  ADD INDEX IF NOT EXISTS `idx_reports_target` (`target_type`, `target_id`);

-- Ensure user indexes for admin search
ALTER TABLE `users`
  ADD INDEX IF NOT EXISTS `idx_users_role` (`role`),
  ADD INDEX IF NOT EXISTS `idx_users_account_status` (`account_status`);
