CREATE DATABASE IF NOT EXISTS studentos_ai
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE studentos_ai;

CREATE TABLE IF NOT EXISTS opportunities (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  title VARCHAR(200) NOT NULL,
  description TEXT NULL,
  type ENUM('JOB','INTERNSHIP','APPRENTICESHIP','FREELANCE','HACKATHON','COMPETITION','SCHOLARSHIP','CERTIFICATION','OTHER') NOT NULL,
  company_id BIGINT UNSIGNED NULL,
  role VARCHAR(150) NULL,
  location VARCHAR(150) NULL,
  remote BOOLEAN NOT NULL DEFAULT FALSE,
  employment_type ENUM('FULL_TIME','PART_TIME','CONTRACT','TEMPORARY') NULL,
  experience_level ENUM('FRESHER','ENTRY','JUNIOR','MID','SENIOR') NULL,
  salary_min DECIMAL(12,2) NULL,
  salary_max DECIMAL(12,2) NULL,
  currency VARCHAR(10) NOT NULL DEFAULT 'INR',
  application_url VARCHAR(500) NULL,
  source ENUM('INTERNAL','EXTERNAL_API','PARTNER','ADMIN') NOT NULL DEFAULT 'INTERNAL',
  source_opportunity_id VARCHAR(200) NULL,
  published_at DATETIME NULL,
  application_deadline DATETIME NULL,
  status ENUM('ACTIVE','CLOSED','EXPIRED','DRAFT') NOT NULL DEFAULT 'DRAFT',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_opportunities_company
    FOREIGN KEY (company_id) REFERENCES companies(id)
    ON DELETE SET NULL,
  UNIQUE KEY uk_opportunities_source_external_id (source, source_opportunity_id),
  INDEX idx_opportunities_type (type),
  INDEX idx_opportunities_company (company_id),
  INDEX idx_opportunities_status (status),
  INDEX idx_opportunities_deadline (application_deadline),
  INDEX idx_opportunities_location (location),
  INDEX idx_opportunities_published (published_at)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS opportunity_requirements (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  opportunity_id BIGINT NOT NULL,
  minimum_cgpa DECIMAL(4,2) NULL,
  maximum_backlogs INT NULL,
  required_degree VARCHAR(100) NULL,
  required_branch VARCHAR(50) NULL,
  graduation_year INT NULL,
  minimum_experience DECIMAL(4,1) NULL,
  required_skills JSON NULL,
  preferred_skills JSON NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_opportunity_requirements_opportunity
    FOREIGN KEY (opportunity_id) REFERENCES opportunities(id)
    ON DELETE CASCADE,
  UNIQUE KEY uk_opportunity_requirements_opportunity (opportunity_id),
  INDEX idx_opportunity_requirements_opportunity (opportunity_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS saved_opportunities (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT UNSIGNED NOT NULL,
  opportunity_id BIGINT NOT NULL,
  saved_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_saved_opportunities_user
    FOREIGN KEY (user_id) REFERENCES users(id)
    ON DELETE CASCADE,
  CONSTRAINT fk_saved_opportunities_opportunity
    FOREIGN KEY (opportunity_id) REFERENCES opportunities(id)
    ON DELETE CASCADE,
  UNIQUE KEY uk_saved_opportunities_user_opportunity (user_id, opportunity_id),
  INDEX idx_saved_opportunities_user (user_id),
  INDEX idx_saved_opportunities_opportunity (opportunity_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS opportunity_applications (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT UNSIGNED NOT NULL,
  opportunity_id BIGINT NOT NULL,
  status ENUM('INTERESTED','APPLIED','SHORTLISTED','INTERVIEW','OFFERED','REJECTED','WITHDRAWN') NOT NULL DEFAULT 'INTERESTED',
  applied_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  last_updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  notes TEXT NULL,
  CONSTRAINT fk_opportunity_applications_user
    FOREIGN KEY (user_id) REFERENCES users(id)
    ON DELETE CASCADE,
  CONSTRAINT fk_opportunity_applications_opportunity
    FOREIGN KEY (opportunity_id) REFERENCES opportunities(id)
    ON DELETE CASCADE,
  UNIQUE KEY uk_opportunity_applications_user_opportunity (user_id, opportunity_id),
  INDEX idx_opportunity_applications_user (user_id),
  INDEX idx_opportunity_applications_opportunity (opportunity_id),
  INDEX idx_opportunity_applications_status (status)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS opportunity_application_history (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  application_id BIGINT NOT NULL,
  from_status VARCHAR(30) NULL,
  to_status VARCHAR(30) NOT NULL,
  notes TEXT NULL,
  changed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_opp_application_history_application
    FOREIGN KEY (application_id) REFERENCES opportunity_applications(id)
    ON DELETE CASCADE,
  INDEX idx_opp_application_history_application (application_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS opportunity_activity (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT UNSIGNED NOT NULL,
  opportunity_id BIGINT NOT NULL,
  activity_type ENUM('VIEWED','SAVED','APPLIED','REJECTED','OFFERED') NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_opportunity_activity_user
    FOREIGN KEY (user_id) REFERENCES users(id)
    ON DELETE CASCADE,
  CONSTRAINT fk_opportunity_activity_opportunity
    FOREIGN KEY (opportunity_id) REFERENCES opportunities(id)
    ON DELETE CASCADE,
  UNIQUE KEY uk_opportunity_activity_user_opportunity_type (user_id, opportunity_id, activity_type),
  INDEX idx_opportunity_activity_user (user_id),
  INDEX idx_opportunity_activity_opportunity (opportunity_id)
) ENGINE=InnoDB;
