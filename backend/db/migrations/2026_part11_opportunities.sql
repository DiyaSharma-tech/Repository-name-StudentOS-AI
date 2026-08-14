-- Part 11 migration: Opportunities & Job/Internship Marketplace
-- Idempotent: safe to re-run.
-- Run AFTER 2026_part10_placement.sql (uses companies + users + placement_notifications).

-- ---------------------------------------------------------------------------
-- Core opportunity catalog
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS opportunities (
  id                    BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  title                 VARCHAR(200) NOT NULL,
  description           TEXT NULL,
  type                  ENUM('JOB','FULL_TIME','PART_TIME','CONTRACT','INTERNSHIP','APPRENTICESHIP','FREELANCE',
                             'HACKATHON','COMPETITION','SCHOLARSHIP','CERTIFICATION','OTHER')
                        NOT NULL DEFAULT 'JOB',
  company_id            BIGINT UNSIGNED NULL,
  role                  VARCHAR(150) NULL,
  location              VARCHAR(150) NULL,
  remote                BOOLEAN NOT NULL DEFAULT FALSE,
  employment_type       ENUM('FULL_TIME','PART_TIME','CONTRACT','TEMPORARY') NULL,
  experience_level      ENUM('FRESHER','ENTRY','JUNIOR','MID','SENIOR') NULL,
  salary_min            DECIMAL(12,2) NULL,
  salary_max            DECIMAL(12,2) NULL,
  currency              VARCHAR(10) NOT NULL DEFAULT 'INR',
  application_url       VARCHAR(500) NULL,
  source                ENUM('INTERNAL','ADMIN','EXTERNAL_API','IMPORTED','DEMO','PARTNER')
                        NOT NULL DEFAULT 'INTERNAL',
  source_opportunity_id VARCHAR(200) NULL,
  published_at          TIMESTAMP NULL,
  application_deadline  TIMESTAMP NULL,
  status                ENUM('ACTIVE','CLOSED','EXPIRED','DRAFT')
                        NOT NULL DEFAULT 'DRAFT',
  created_at            TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at            TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_opportunities_type (type),
  KEY idx_opportunities_company (company_id),
  KEY idx_opportunities_status (status),
  KEY idx_opportunities_deadline (application_deadline),
  KEY idx_opportunities_location (location),
  KEY idx_opportunities_published (published_at),
  KEY idx_opportunities_source (source, source_opportunity_id),
  CONSTRAINT fk_opportunities_company FOREIGN KEY (company_id)
    REFERENCES companies (id) ON DELETE SET NULL
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------------
-- Opportunity-specific requirements (eligibility source for US-OPP-07)
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS opportunity_requirements (
  id                 BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  opportunity_id     BIGINT UNSIGNED NOT NULL,
  minimum_cgpa       DECIMAL(4,2) NULL,
  maximum_backlogs   INT NULL,
  required_degree    VARCHAR(100) NULL,
  required_branch    VARCHAR(50) NULL,
  graduation_year    INT NULL,
  minimum_experience DECIMAL(4,1) NULL,
  required_skills    JSON NULL,
  preferred_skills   JSON NULL,
  created_at         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_opportunity_requirements_opportunity (opportunity_id),
  CONSTRAINT fk_opportunity_requirements_opportunity FOREIGN KEY (opportunity_id)
    REFERENCES opportunities (id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------------
-- Saved opportunities (watchlist, US-OPP-11)
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS saved_opportunities (
  id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id         BIGINT UNSIGNED NOT NULL,
  opportunity_id  BIGINT UNSIGNED NOT NULL,
  saved_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_saved_opportunities_user_opportunity (user_id, opportunity_id),
  KEY idx_saved_opportunities_user (user_id),
  KEY idx_saved_opportunities_opportunity (opportunity_id),
  CONSTRAINT fk_saved_opportunities_user FOREIGN KEY (user_id)
    REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_saved_opportunities_opportunity FOREIGN KEY (opportunity_id)
    REFERENCES opportunities (id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------------
-- Opportunity applications (tracking, US-OPP-12) - separate from Part 10
-- placement_applications; general marketplace records live here.
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS opportunity_applications (
  id               BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id          BIGINT UNSIGNED NOT NULL,
  opportunity_id   BIGINT UNSIGNED NOT NULL,
  status           ENUM('INTERESTED','APPLIED','ASSESSMENT','SHORTLISTED','INTERVIEW',
                        'OFFERED','SELECTED','REJECTED','WITHDRAWN')
                   NOT NULL DEFAULT 'INTERESTED',
  applied_at       TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  last_updated_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  notes            TEXT NULL,
  UNIQUE KEY uk_opportunity_applications_user_opportunity (user_id, opportunity_id),
  KEY idx_opportunity_applications_user (user_id),
  KEY idx_opportunity_applications_opportunity (opportunity_id),
  KEY idx_opportunity_applications_status (status),
  CONSTRAINT fk_opportunity_applications_user FOREIGN KEY (user_id)
    REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_opportunity_applications_opportunity FOREIGN KEY (opportunity_id)
    REFERENCES opportunities (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS opportunity_application_history (
  id                BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  application_id    BIGINT UNSIGNED NOT NULL,
  from_status       VARCHAR(30) NULL,
  to_status         VARCHAR(30) NOT NULL,
  notes             TEXT NULL,
  changed_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_opp_app_history_application (application_id),
  CONSTRAINT fk_opp_app_history_application FOREIGN KEY (application_id)
    REFERENCES opportunity_applications (id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------------
-- Opportunity activity (US-OPP-17, VIEWED/SAVED/APPLIED/REJECTED/OFFERED)
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS opportunity_activity (
  id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id         BIGINT UNSIGNED NOT NULL,
  opportunity_id  BIGINT UNSIGNED NOT NULL,
  activity_type   ENUM('VIEWED','SAVED','APPLIED','REJECTED','OFFERED') NOT NULL,
  created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_opportunity_activity_user (user_id, created_at),
  KEY idx_opportunity_activity_opportunity (opportunity_id),
  KEY idx_opportunity_activity_user_opp (user_id, opportunity_id),
  CONSTRAINT fk_opportunity_activity_user FOREIGN KEY (user_id)
    REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_opportunity_activity_opportunity FOREIGN KEY (opportunity_id)
    REFERENCES opportunities (id) ON DELETE CASCADE
) ENGINE=InnoDB;
