ALTER TABLE users
  MODIFY role ENUM('STUDENT','TEACHER','ADMIN','SUPER_ADMIN','MODERATOR','PLACEMENT_ADMIN','CONTENT_MODERATOR')
    NOT NULL DEFAULT 'STUDENT';

SET @has_user_status = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='users' AND column_name='account_status');
SET @sql = IF(@has_user_status=0, 'ALTER TABLE users ADD COLUMN account_status VARCHAR(30) NOT NULL DEFAULT ''ACTIVE'' AFTER active, ADD COLUMN status_reason VARCHAR(1000) NULL AFTER account_status, ADD COLUMN status_changed_by BIGINT UNSIGNED NULL AFTER status_reason, ADD COLUMN status_changed_at DATETIME NULL AFTER status_changed_by, ADD COLUMN suspended_until DATETIME NULL AFTER status_changed_at, ADD INDEX idx_users_account_status (account_status), ADD INDEX idx_users_role_status (role, account_status), ADD INDEX idx_users_created_at (created_at)', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql_sync_status = IF(@has_user_status=0, 'UPDATE users SET account_status=IF(active=1,''ACTIVE'',''INACTIVE'')', 'SELECT 1');
PREPARE stmt_sync FROM @sql_sync_status; EXECUTE stmt_sync; DEALLOCATE PREPARE stmt_sync;

ALTER TABLE communities
  MODIFY status ENUM('ACTIVE','SUSPENDED','ARCHIVED') NOT NULL DEFAULT 'ACTIVE';

ALTER TABLE reports
  MODIFY status ENUM('OPEN','UNDER_REVIEW','RESOLVED','REJECTED','ESCALATED','REVIEWED','DISMISSED')
    NOT NULL DEFAULT 'OPEN';

SET @has_report_admin = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='reports' AND column_name='assigned_moderator_id');
SET @sql2 = IF(@has_report_admin=0, 'ALTER TABLE reports ADD COLUMN assigned_moderator_id BIGINT UNSIGNED NULL, ADD COLUMN reviewed_by BIGINT UNSIGNED NULL, ADD COLUMN reviewed_at DATETIME NULL, ADD COLUMN resolved_by BIGINT UNSIGNED NULL, ADD COLUMN resolved_at DATETIME NULL, ADD COLUMN resolution_action VARCHAR(50) NULL, ADD COLUMN resolution_notes VARCHAR(2000) NULL, ADD COLUMN version BIGINT NOT NULL DEFAULT 0, ADD INDEX idx_reports_assigned (assigned_moderator_id, status), ADD INDEX idx_reports_created (created_at)', 'SELECT 1');
PREPARE stmt2 FROM @sql2; EXECUTE stmt2; DEALLOCATE PREPARE stmt2;

ALTER TABLE opportunities
  MODIFY status ENUM('ACTIVE','CLOSED','EXPIRED','DRAFT','ARCHIVED') NOT NULL DEFAULT 'DRAFT';

CREATE TABLE IF NOT EXISTS audit_logs (
  id BIGINT NOT NULL AUTO_INCREMENT,
  actor_id BIGINT UNSIGNED NOT NULL,
  actor_role VARCHAR(40) NOT NULL,
  action VARCHAR(80) NOT NULL,
  target_type VARCHAR(60) NOT NULL,
  target_id BIGINT NULL,
  description VARCHAR(2000) NOT NULL,
  ip_address VARCHAR(64) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  INDEX idx_audit_actor_created (actor_id, created_at),
  INDEX idx_audit_action_created (action, created_at),
  INDEX idx_audit_target (target_type, target_id),
  CONSTRAINT fk_audit_actor FOREIGN KEY (actor_id) REFERENCES users(id)
);

CREATE TABLE IF NOT EXISTS moderation_actions (
  id BIGINT NOT NULL AUTO_INCREMENT,
  report_id BIGINT NULL,
  admin_id BIGINT UNSIGNED NOT NULL,
  target_type VARCHAR(40) NOT NULL,
  target_id BIGINT NULL,
  action VARCHAR(60) NOT NULL,
  reason VARCHAR(1000) NULL,
  notes VARCHAR(2000) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  INDEX idx_moderation_report (report_id),
  INDEX idx_moderation_admin_created (admin_id, created_at),
  INDEX idx_moderation_target (target_type, target_id),
  CONSTRAINT fk_moderation_report FOREIGN KEY (report_id) REFERENCES reports(id),
  CONSTRAINT fk_moderation_admin FOREIGN KEY (admin_id) REFERENCES users(id)
);

CREATE TABLE IF NOT EXISTS announcements (
  id BIGINT NOT NULL AUTO_INCREMENT,
  title VARCHAR(180) NOT NULL,
  content TEXT NOT NULL,
  type VARCHAR(30) NOT NULL,
  target_audience VARCHAR(40) NOT NULL,
  community_id BIGINT NULL,
  created_by BIGINT UNSIGNED NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
  published_at DATETIME NULL,
  expires_at DATETIME NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  INDEX idx_announcements_status_published (status, published_at),
  INDEX idx_announcements_audience (target_audience, status),
  INDEX idx_announcements_community (community_id),
  CONSTRAINT fk_announcements_creator FOREIGN KEY (created_by) REFERENCES users(id),
  CONSTRAINT fk_announcements_community FOREIGN KEY (community_id) REFERENCES communities(id)
);

CREATE TABLE IF NOT EXISTS system_settings (
  setting_key VARCHAR(120) NOT NULL,
  setting_value VARCHAR(2000) NOT NULL,
  description VARCHAR(500) NULL,
  updated_by BIGINT UNSIGNED NOT NULL,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (setting_key),
  CONSTRAINT fk_system_settings_admin FOREIGN KEY (updated_by) REFERENCES users(id)
);
