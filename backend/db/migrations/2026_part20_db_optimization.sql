-- ============================================================
-- STUDENTOS-AI — PART 20 DATABASE INTEGRITY & PERFORMANCE OPTIMIZATION
-- ============================================================

-- Ensure character set is utf8mb4 across tables
ALTER DATABASE `studentos_ai` CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- Optimization Indexes for High-Traffic Queries

-- 1. Users & Profiles
CREATE INDEX IF NOT EXISTS `idx_users_role_status` ON `users` (`role`, `account_status`);
CREATE INDEX IF NOT EXISTS `idx_users_last_login` ON `users` (`last_login_at`);

-- 2. Opportunities & Applications
CREATE INDEX IF NOT EXISTS `idx_opp_status_deadline` ON `opportunities` (`status`, `deadline`);
CREATE INDEX IF NOT EXISTS `idx_opp_type_status` ON `opportunities` (`type`, `status`);
CREATE INDEX IF NOT EXISTS `idx_app_user_status` ON `opportunity_applications` (`user_id`, `status`);
CREATE INDEX IF NOT EXISTS `idx_app_opp_status` ON `opportunity_applications` (`opportunity_id`, `status`);

-- 3. Community Posts, Comments & Engagement
CREATE INDEX IF NOT EXISTS `idx_posts_comm_status_created` ON `posts` (`community_id`, `status`, `created_at` DESC);
CREATE INDEX IF NOT EXISTS `idx_posts_author_created` ON `posts` (`author_id`, `created_at` DESC);
CREATE INDEX IF NOT EXISTS `idx_comments_post_created` ON `comments` (`post_id`, `created_at` ASC);

-- 4. News & Career Intelligence
CREATE INDEX IF NOT EXISTS `idx_news_cat_pub` ON `news_articles` (`category`, `published_at` DESC);
CREATE INDEX IF NOT EXISTS `idx_saved_news_user_saved` ON `saved_news` (`user_id`, `saved_at` DESC);

-- 5. AI Copilot & Messaging
CREATE INDEX IF NOT EXISTS `idx_ai_conv_user_updated` ON `ai_conversations` (`user_id`, `updated_at` DESC);
CREATE INDEX IF NOT EXISTS `idx_ai_msg_conv_created` ON `ai_messages` (`conversation_id`, `created_at` ASC);

-- 6. Audit & Platform Reports
CREATE INDEX IF NOT EXISTS `idx_audit_actor_created` ON `audit_logs` (`actor_id`, `created_at` DESC);
CREATE INDEX IF NOT EXISTS `idx_audit_action_created` ON `audit_logs` (`action`, `created_at` DESC);
CREATE INDEX IF NOT EXISTS `idx_reports_status_target` ON `reports` (`status`, `target_type`, `target_id`);
