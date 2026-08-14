-- =====================================================================
-- Part 10 migration: Placement Management
--   * student_profiles gains academic fields (cgpa/backlogs/graduation/
--     experience) used by EligibilityService - nullable, so missing data
--     yields UNKNOWN eligibility, never ELIGIBLE.
--   * placement_readiness gains the deterministic readiness components.
--   * Placement tables are created with IF NOT EXISTS (idempotent).
-- Idempotent via information_schema checks (MySQL 8.0 has no
-- ADD COLUMN IF NOT EXISTS).
-- =====================================================================

SET @has_cgpa = (SELECT COUNT(*) FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'student_profiles' AND column_name = 'cgpa');
SET @sql = IF(@has_cgpa = 0,
  'ALTER TABLE student_profiles
     ADD COLUMN cgpa DECIMAL(4,2) NULL AFTER linkedin_url,
     ADD COLUMN backlogs INT NULL AFTER cgpa,
     ADD COLUMN graduation_year INT NULL AFTER backlogs,
     ADD COLUMN years_of_experience DECIMAL(4,1) NULL AFTER graduation_year',
  'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @has_coding = (SELECT COUNT(*) FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'placement_readiness' AND column_name = 'coding_score');
SET @sql2 = IF(@has_coding = 0,
  'ALTER TABLE placement_readiness
     ADD COLUMN coding_score TINYINT UNSIGNED NOT NULL DEFAULT 0 AFTER communication,
     ADD COLUMN skills_score TINYINT UNSIGNED NOT NULL DEFAULT 0 AFTER coding_score,
     ADD COLUMN roadmap_score TINYINT UNSIGNED NOT NULL DEFAULT 0 AFTER skills_score,
     ADD COLUMN projects_score TINYINT UNSIGNED NOT NULL DEFAULT 0 AFTER roadmap_score,
     ADD COLUMN consistency_score TINYINT UNSIGNED NOT NULL DEFAULT 0 AFTER projects_score',
  'SELECT 1');
PREPARE stmt2 FROM @sql2;
EXECUTE stmt2;
DEALLOCATE PREPARE stmt2;

CREATE TABLE IF NOT EXISTS companies (
  id          BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  name        VARCHAR(150) NOT NULL,
  description TEXT NULL,
  industry    VARCHAR(100) NULL,
  website     VARCHAR(300) NULL,
  location    VARCHAR(150) NULL,
  company_size VARCHAR(50) NULL,
  logo_url    VARCHAR(500) NULL,
  active      BOOLEAN NOT NULL DEFAULT TRUE,
  created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_companies_name (name),
  KEY idx_companies_active (active)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS company_requirements (
  id                 BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  company_id         BIGINT UNSIGNED NOT NULL,
  minimum_cgpa       DECIMAL(4,2) NULL,
  maximum_backlogs   INT NULL,
  required_degree    VARCHAR(100) NULL,
  required_branch    VARCHAR(50) NULL,
  minimum_experience DECIMAL(4,1) NULL,
  required_skills    JSON NULL,
  preferred_skills   JSON NULL,
  graduation_year    INT NULL,
  location           VARCHAR(150) NULL,
  created_at         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uq_company_requirements_company (company_id),
  CONSTRAINT fk_company_requirements_company FOREIGN KEY (company_id) REFERENCES companies (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS placement_drives (
  id                   BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  company_id           BIGINT UNSIGNED NOT NULL,
  title                VARCHAR(200) NOT NULL,
  role                 VARCHAR(150) NOT NULL,
  description          TEXT NULL,
  location             VARCHAR(150) NULL,
  drive_type           VARCHAR(50) NOT NULL DEFAULT 'ON_CAMPUS',
  start_date           DATE NULL,
  end_date             DATE NULL,
  application_deadline DATE NULL,
  status               ENUM('UPCOMING','OPEN','CLOSED','COMPLETED','CANCELLED') NOT NULL DEFAULT 'UPCOMING',
  minimum_cgpa         DECIMAL(4,2) NULL,
  maximum_backlogs     INT NULL,
  required_degree      VARCHAR(100) NULL,
  required_branch      VARCHAR(50) NULL,
  required_skills      JSON NULL,
  salary_min           DECIMAL(12,2) NULL,
  salary_max           DECIMAL(12,2) NULL,
  created_at           TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at           TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_drives_company (company_id),
  KEY idx_drives_status (status),
  KEY idx_drives_deadline (application_deadline),
  CONSTRAINT fk_drives_company FOREIGN KEY (company_id) REFERENCES companies (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS placement_applications (
  id               BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id          BIGINT UNSIGNED NOT NULL,
  drive_id         BIGINT UNSIGNED NOT NULL,
  status           ENUM('APPLIED','SHORTLISTED','ASSESSMENT','INTERVIEW','SELECTED','REJECTED','WITHDRAWN','OFFERED') NOT NULL DEFAULT 'APPLIED',
  applied_at       TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  last_updated_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  withdrawn_at     DATETIME NULL,
  notes            TEXT NULL,
  UNIQUE KEY uq_application_user_drive (user_id, drive_id),
  KEY idx_applications_user (user_id),
  KEY idx_applications_drive (drive_id),
  KEY idx_applications_status (status),
  CONSTRAINT fk_applications_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_applications_drive FOREIGN KEY (drive_id) REFERENCES placement_drives (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS application_status_history (
  id             BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  application_id BIGINT UNSIGNED NOT NULL,
  old_status     VARCHAR(30) NOT NULL,
  new_status     VARCHAR(30) NOT NULL,
  changed_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  notes          VARCHAR(300) NULL,
  KEY idx_status_history_application (application_id),
  CONSTRAINT fk_status_history_application FOREIGN KEY (application_id) REFERENCES placement_applications (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS placement_interview_rounds (
  id             BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  application_id BIGINT UNSIGNED NOT NULL,
  round_number   INT NOT NULL DEFAULT 1,
  round_type     ENUM('ONLINE_ASSESSMENT','CODING','TECHNICAL','SYSTEM_DESIGN','HR','MANAGERIAL','FINAL') NOT NULL,
  scheduled_at   DATETIME NULL,
  status         ENUM('SCHEDULED','COMPLETED','CANCELLED','PENDING') NOT NULL DEFAULT 'SCHEDULED',
  result         VARCHAR(30) NULL,
  feedback       TEXT NULL,
  created_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_rounds_application (application_id),
  KEY idx_rounds_scheduled (scheduled_at),
  CONSTRAINT fk_rounds_application FOREIGN KEY (application_id) REFERENCES placement_applications (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS placement_offers (
  id             BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  application_id BIGINT UNSIGNED NOT NULL,
  role           VARCHAR(150) NOT NULL,
  salary         DECIMAL(12,2) NULL,
  location       VARCHAR(150) NULL,
  offer_date     DATE NULL,
  joining_date   DATE NULL,
  status         ENUM('RECEIVED','ACCEPTED','DECLINED','WITHDRAWN') NOT NULL DEFAULT 'RECEIVED',
  created_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uq_offer_application (application_id),
  CONSTRAINT fk_offers_application FOREIGN KEY (application_id) REFERENCES placement_applications (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS placement_notifications (
  id           BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id      BIGINT UNSIGNED NOT NULL,
  type         VARCHAR(50) NOT NULL,
  title        VARCHAR(200) NOT NULL,
  message      TEXT NOT NULL,
  reference_id BIGINT NULL,
  is_read      BOOLEAN NOT NULL DEFAULT FALSE,
  created_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_placement_notifications_user (user_id, created_at),
  CONSTRAINT fk_placement_notifications_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS student_target_companies (
  id         BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id    BIGINT UNSIGNED NOT NULL,
  company_id BIGINT UNSIGNED NOT NULL,
  priority   INT NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uq_target_user_company (user_id, company_id),
  KEY idx_targets_user_priority (user_id, priority),
  CONSTRAINT fk_targets_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_targets_company FOREIGN KEY (company_id) REFERENCES companies (id) ON DELETE CASCADE
) ENGINE=InnoDB;
