CREATE DATABASE IF NOT EXISTS studentos_ai
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE studentos_ai;

CREATE TABLE IF NOT EXISTS users (
  id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  name            VARCHAR(100)  NOT NULL,
  email           VARCHAR(255)  NOT NULL UNIQUE,
  phone           VARCHAR(20)   NOT NULL UNIQUE,
  password_hash   VARCHAR(255)  NOT NULL,
  email_verified  BOOLEAN       NOT NULL DEFAULT FALSE,
  phone_verified  BOOLEAN       NOT NULL DEFAULT FALSE,
  role            ENUM('STUDENT','TEACHER','ADMIN') NOT NULL DEFAULT 'STUDENT',
  active          BOOLEAN       NOT NULL DEFAULT TRUE,
  created_at      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  last_login_at   TIMESTAMP     NULL DEFAULT NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS email_otps (
  id            BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id       BIGINT UNSIGNED NOT NULL,
  otp_hash      CHAR(64)        NOT NULL,
  expires_at    DATETIME        NOT NULL,
  attempt_count INT             NOT NULL DEFAULT 0,
  verified_at   DATETIME        NULL,
  created_at    TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_email_otps_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS phone_otps (
  id            BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id       BIGINT UNSIGNED NOT NULL,
  otp_hash      CHAR(64)        NOT NULL,
  expires_at    DATETIME        NOT NULL,
  attempt_count INT             NOT NULL DEFAULT 0,
  verified_at   DATETIME        NULL,
  created_at    TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_phone_otps_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS refresh_tokens (
  id          BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id     BIGINT UNSIGNED NOT NULL,
  token_hash  CHAR(64)        NOT NULL UNIQUE,
  expires_at  DATETIME        NOT NULL,
  revoked_at  DATETIME        NULL,
  created_at  TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_refresh_tokens_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS student_profiles (
  id                 BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id            BIGINT UNSIGNED NOT NULL UNIQUE,
  college            VARCHAR(150),
  department         VARCHAR(150),
  branch             VARCHAR(50),
  semester           INT,
  section            VARCHAR(10),
  skills             JSON,
  interests          JSON,
  favorite_subjects  JSON,
  weak_subjects      JSON,
  career_goal        VARCHAR(200),
  dream_company      VARCHAR(150),
  github_url         VARCHAR(255),
  linkedin_url       VARCHAR(255),
  -- Part 10: academic facts used by placement eligibility. Null = not
  -- provided by the student -> the eligibility check reports UNKNOWN for
  -- that condition instead of assuming the student is eligible.
  cgpa               DECIMAL(4,2) NULL,
  backlogs           INT NULL,
  graduation_year    INT NULL,
  years_of_experience DECIMAL(4,1) NULL,
  created_at         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_student_profiles_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- =====================================================================
-- Part 4: Classroom / Learning Management System
-- =====================================================================

-- Global subject catalog (not per-user). Admin-manageable in a later part.
CREATE TABLE IF NOT EXISTS subjects (
  id                 BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  name               VARCHAR(100) NOT NULL,
  code               VARCHAR(20)  NOT NULL UNIQUE,
  description        VARCHAR(300) NOT NULL,
  short_description  VARCHAR(150) NULL,
  icon               VARCHAR(50)  NOT NULL DEFAULT '📘',
  difficulty         ENUM('EASY','MEDIUM','HARD') NOT NULL DEFAULT 'MEDIUM',
  active             BOOLEAN NOT NULL DEFAULT TRUE,
  display_order      INT NOT NULL DEFAULT 0,
  created_at         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS topics (
  id                BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  subject_id        BIGINT UNSIGNED NOT NULL,
  title             VARCHAR(200) NOT NULL,
  description       VARCHAR(400) NOT NULL,
  content           MEDIUMTEXT   NOT NULL,
  difficulty        ENUM('EASY','MEDIUM','HARD') NOT NULL DEFAULT 'MEDIUM',
  estimated_minutes INT NOT NULL DEFAULT 20,
  display_order     INT NOT NULL DEFAULT 0,
  active            BOOLEAN NOT NULL DEFAULT TRUE,
  created_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_topics_subject FOREIGN KEY (subject_id) REFERENCES subjects (id) ON DELETE CASCADE,
  KEY idx_topics_subject_order (subject_id, display_order)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS learning_resources (
  id            BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  topic_id      BIGINT UNSIGNED NOT NULL,
  title         VARCHAR(200) NOT NULL,
  type          ENUM('VIDEO','PDF','ARTICLE','DOCUMENTATION','CODE','EXAMPLE') NOT NULL DEFAULT 'ARTICLE',
  url           VARCHAR(500) NOT NULL,
  description   VARCHAR(300) NULL,
  display_order INT NOT NULL DEFAULT 0,
  created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_resources_topic FOREIGN KEY (topic_id) REFERENCES topics (id) ON DELETE CASCADE,
  KEY idx_resources_topic_order (topic_id, display_order)
) ENGINE=InnoDB;

-- One progress record per student per topic.
CREATE TABLE IF NOT EXISTS topic_progress (
  id                  BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id             BIGINT UNSIGNED NOT NULL,
  topic_id            BIGINT UNSIGNED NOT NULL,
  completed           BOOLEAN NOT NULL DEFAULT FALSE,
  progress_percentage TINYINT UNSIGNED NOT NULL DEFAULT 0,
  started_at          DATETIME NULL,
  completed_at        DATETIME NULL,
  last_accessed_at    DATETIME NULL,
  created_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uq_topic_progress_user_topic (user_id, topic_id),
  CONSTRAINT fk_topic_progress_user  FOREIGN KEY (user_id)  REFERENCES users (id)  ON DELETE CASCADE,
  CONSTRAINT fk_topic_progress_topic FOREIGN KEY (topic_id) REFERENCES topics (id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- =====================================================================
-- Part 3: dashboard source tables (owned by their future modules)
-- =====================================================================

-- Coding (Part 6: arena tables; coding_progress/submissions reshaped)
CREATE TABLE IF NOT EXISTS coding_progress (
  id                BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id           BIGINT UNSIGNED NOT NULL UNIQUE,
  current_streak    INT NOT NULL DEFAULT 0,
  longest_streak    INT NOT NULL DEFAULT 0,
  last_activity_date DATE NULL,
  CONSTRAINT fk_coding_progress_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS coding_languages (
  id                   BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  name                 VARCHAR(50) NOT NULL UNIQUE,
  display_name         VARCHAR(100) NOT NULL,
  version              VARCHAR(50) NOT NULL DEFAULT '',
  default_starter_code MEDIUMTEXT NOT NULL,
  active               BOOLEAN NOT NULL DEFAULT TRUE,
  created_at           TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS coding_problems (
  id                     BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  slug                   VARCHAR(100) NOT NULL UNIQUE,
  title                  VARCHAR(150) NOT NULL,
  description            MEDIUMTEXT NOT NULL,
  difficulty             ENUM('EASY','MEDIUM','HARD') NOT NULL DEFAULT 'EASY',
  topic                  ENUM('ARRAYS','STRINGS','LINKED_LIST','STACK','QUEUE','TREE','GRAPH','DP','GREEDY','SEARCHING','SORTING') NOT NULL DEFAULT 'ARRAYS',
  sample_input           MEDIUMTEXT NOT NULL,
  sample_output          MEDIUMTEXT NOT NULL,
  starter_code_java      MEDIUMTEXT NOT NULL,
  starter_code_python    MEDIUMTEXT NOT NULL,
  starter_code_js        MEDIUMTEXT NOT NULL,
  xp_reward              INT NOT NULL DEFAULT 10,
  time_limit_ms          INT NOT NULL DEFAULT 2000,
  memory_limit_kb        INT NOT NULL DEFAULT 131072,
  active                 BOOLEAN NOT NULL DEFAULT TRUE,
  display_order          INT NOT NULL DEFAULT 0,
  created_at             TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_problems_active (active, display_order)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS coding_test_cases (
  id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  problem_id      BIGINT UNSIGNED NOT NULL,
  input           MEDIUMTEXT NOT NULL,
  expected_output MEDIUMTEXT NOT NULL,
  is_hidden       BOOLEAN NOT NULL DEFAULT FALSE,
  display_order   INT NOT NULL DEFAULT 0,
  created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_test_cases_problem (problem_id, display_order),
  CONSTRAINT fk_test_cases_problem FOREIGN KEY (problem_id) REFERENCES coding_problems (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS coding_submissions (
  id                BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id           BIGINT UNSIGNED NOT NULL,
  problem_id        BIGINT UNSIGNED NULL,
  problem_name      VARCHAR(150) NOT NULL,
  difficulty        ENUM('EASY','MEDIUM','HARD') NOT NULL DEFAULT 'EASY',
  language          VARCHAR(50) NULL,
  status            ENUM('PENDING','RUNNING','ACCEPTED','SOLVED','ATTEMPTED','WRONG_ANSWER','TIME_LIMIT','MEMORY_LIMIT','COMPILATION_ERROR','RUNTIME_ERROR','SYSTEM_ERROR') NOT NULL DEFAULT 'PENDING',
  source_code       MEDIUMTEXT NULL,
  xp_earned         INT NOT NULL DEFAULT 0,
  execution_time_ms INT NULL,
  memory_used_kb    INT NULL,
  test_cases_passed INT NULL,
  test_cases_total  INT NULL,
  score             INT NULL,
  created_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_submissions_user (user_id, created_at),
  INDEX idx_submissions_problem (problem_id),
  CONSTRAINT fk_coding_submissions_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_coding_submissions_problem FOREIGN KEY (problem_id) REFERENCES coding_problems (id) ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS user_coding_progress (
  id                 BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id            BIGINT UNSIGNED NOT NULL,
  problem_id         BIGINT UNSIGNED NOT NULL,
  solved             BOOLEAN NOT NULL DEFAULT FALSE,
  attempts           INT NOT NULL DEFAULT 0,
  first_solved_at    TIMESTAMP NULL,
  last_submitted_at  TIMESTAMP NULL,
  created_at         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uq_ucp_user_problem (user_id, problem_id),
  CONSTRAINT fk_ucp_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_ucp_problem FOREIGN KEY (problem_id) REFERENCES coding_problems (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS coding_topic_progress (
  id           BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id      BIGINT UNSIGNED NOT NULL,
  topic        ENUM('ARRAYS','STRINGS','LINKED_LIST','STACK','QUEUE','TREE','GRAPH','DP','GREEDY','SEARCHING','SORTING') NOT NULL,
  solved_count INT NOT NULL DEFAULT 0,
  updated_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uq_ctp_user_topic (user_id, topic),
  CONSTRAINT fk_ctp_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS coding_activity_days (
  id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id         BIGINT UNSIGNED NOT NULL,
  activity_date   DATE NOT NULL,
  problems_solved INT NOT NULL DEFAULT 0,
  created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uq_cad_user_date (user_id, activity_date),
  CONSTRAINT fk_cad_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- XP ledger: single source of truth for all XP. reference_id links the
-- awarding source (e.g. topic_id for TOPIC_COMPLETED) for idempotency.
CREATE TABLE IF NOT EXISTS xp_transactions (
  id           BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id      BIGINT UNSIGNED NOT NULL,
  amount       INT NOT NULL,
  source       VARCHAR(50) NOT NULL,
  reference_id BIGINT NULL,
  created_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_xp_transactions_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  KEY idx_xp_source_ref (source, reference_id)
) ENGINE=InnoDB;

-- Roadmap
-- =====================================================================
-- Part 5: Personalized career roadmap
-- =====================================================================
CREATE TABLE IF NOT EXISTS roadmaps (
  id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id         BIGINT UNSIGNED NOT NULL,
  name            VARCHAR(200) NOT NULL,
  description     VARCHAR(600) NULL,
  career_goal     VARCHAR(150) NULL,
  dream_company   VARCHAR(150) NULL,
  status          ENUM('ACTIVE','COMPLETED','ARCHIVED') NOT NULL DEFAULT 'ACTIVE',
  overall_progress TINYINT UNSIGNED NOT NULL DEFAULT 0,
  version         INT NOT NULL DEFAULT 1,
  generated_by    ENUM('AI','MANUAL','SYSTEM') NOT NULL DEFAULT 'SYSTEM',
  completed_at    DATETIME NULL,
  created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_roadmaps_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  KEY idx_roadmaps_user_status (user_id, status)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS roadmap_milestones (
  id                  BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  roadmap_id          BIGINT UNSIGNED NOT NULL,
  user_id             BIGINT UNSIGNED NOT NULL,
  title               VARCHAR(200) NOT NULL,
  description         VARCHAR(600) NULL,
  category            ENUM('FOUNDATION','PROGRAMMING','DSA','CORE_CS','PROJECT','RESUME','INTERNSHIP','CODING_TEST','INTERVIEW','PLACEMENT') NOT NULL DEFAULT 'FOUNDATION',
  sequence            INT NOT NULL,
  status              ENUM('LOCKED','AVAILABLE','IN_PROGRESS','COMPLETED','SKIPPED','PENDING') NOT NULL DEFAULT 'LOCKED',
  progress_percentage TINYINT UNSIGNED NOT NULL DEFAULT 0,
  estimated_hours     INT NOT NULL DEFAULT 10,
  difficulty          ENUM('EASY','MEDIUM','HARD') NOT NULL DEFAULT 'MEDIUM',
  topic_id            BIGINT UNSIGNED NULL,
  due_date            DATE NULL,
  started_at          DATETIME NULL,
  completed_at        DATETIME NULL,
  created_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_milestones_roadmap FOREIGN KEY (roadmap_id) REFERENCES roadmaps (id) ON DELETE CASCADE,
  CONSTRAINT fk_milestones_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_milestones_topic FOREIGN KEY (topic_id) REFERENCES topics (id) ON DELETE SET NULL,
  UNIQUE KEY uq_milestone_roadmap_sequence (roadmap_id, sequence),
  KEY idx_milestones_roadmap (roadmap_id),
  KEY idx_milestones_status (status)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS roadmap_resources (
  id          BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  milestone_id BIGINT UNSIGNED NOT NULL,
  title       VARCHAR(200) NOT NULL,
  type        ENUM('CLASSROOM_TOPIC','VIDEO','ARTICLE','DOCUMENTATION','CODING_PROBLEM','PROJECT','EXTERNAL_RESOURCE') NOT NULL DEFAULT 'EXTERNAL_RESOURCE',
  url         VARCHAR(500) NULL,
  description VARCHAR(300) NULL,
  topic_id    BIGINT UNSIGNED NULL,
  created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_roadmap_resources_milestone FOREIGN KEY (milestone_id) REFERENCES roadmap_milestones (id) ON DELETE CASCADE,
  CONSTRAINT fk_roadmap_resources_topic FOREIGN KEY (topic_id) REFERENCES topics (id) ON DELETE SET NULL,
  KEY idx_roadmap_resources_milestone (milestone_id)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Resume builder (Part 7)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS resumes (
  id               BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id          BIGINT UNSIGNED NOT NULL,
  title            VARCHAR(150) NOT NULL DEFAULT 'My Resume',
  full_name        VARCHAR(150) NULL,
  email            VARCHAR(150) NULL,
  phone            VARCHAR(30)  NULL,
  location         VARCHAR(150) NULL,
  summary          TEXT NULL,
  career_objective TEXT NULL,
  github_url       VARCHAR(300) NULL,
  linkedin_url     VARCHAR(300) NULL,
  portfolio_url    VARCHAR(300) NULL,
  file_name        VARCHAR(255) NULL,
  is_active        TINYINT(1) NOT NULL DEFAULT 1,
  status           ENUM('DRAFT','ANALYZED') NOT NULL DEFAULT 'DRAFT',
  score            INT NULL,
  ats_score        INT NULL,
  analyzed_at      DATETIME NULL,
  created_at       TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at       TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_resumes_user (user_id),
  KEY idx_resumes_active (user_id, is_active),
  CONSTRAINT fk_resumes_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS resume_education (
  id             BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  resume_id      BIGINT UNSIGNED NOT NULL,
  institution    VARCHAR(200) NOT NULL,
  degree         VARCHAR(150) NULL,
  field_of_study VARCHAR(150) NULL,
  start_date     DATE NULL,
  end_date       DATE NULL,
  grade          VARCHAR(50) NULL,
  description    TEXT NULL,
  display_order  INT NOT NULL DEFAULT 0,
  KEY idx_resume_education_resume (resume_id),
  CONSTRAINT fk_resume_education_resume FOREIGN KEY (resume_id) REFERENCES resumes (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS resume_experience (
  id                BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  resume_id         BIGINT UNSIGNED NOT NULL,
  company           VARCHAR(200) NOT NULL,
  role              VARCHAR(150) NOT NULL,
  location          VARCHAR(150) NULL,
  start_date        DATE NULL,
  end_date          DATE NULL,
  currently_working TINYINT(1) NOT NULL DEFAULT 0,
  description       TEXT NULL,
  display_order     INT NOT NULL DEFAULT 0,
  KEY idx_resume_experience_resume (resume_id),
  CONSTRAINT fk_resume_experience_resume FOREIGN KEY (resume_id) REFERENCES resumes (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS resume_projects (
  id           BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  resume_id    BIGINT UNSIGNED NOT NULL,
  name         VARCHAR(200) NOT NULL,
  description  TEXT NULL,
  technologies JSON NULL,
  github_url   VARCHAR(300) NULL,
  live_url     VARCHAR(300) NULL,
  start_date   DATE NULL,
  end_date     DATE NULL,
  display_order INT NOT NULL DEFAULT 0,
  KEY idx_resume_projects_resume (resume_id),
  CONSTRAINT fk_resume_projects_resume FOREIGN KEY (resume_id) REFERENCES resumes (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS resume_skills (
  id           BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  resume_id    BIGINT UNSIGNED NOT NULL,
  skill_name   VARCHAR(100) NOT NULL,
  category     ENUM('PROGRAMMING','DATABASE','FRAMEWORK','TOOLS','CLOUD','AI_ML','SOFT_SKILL','OTHER') NOT NULL DEFAULT 'OTHER',
  proficiency  TINYINT UNSIGNED NOT NULL DEFAULT 50,
  display_order INT NOT NULL DEFAULT 0,
  KEY idx_resume_skills_resume (resume_id),
  CONSTRAINT fk_resume_skills_resume FOREIGN KEY (resume_id) REFERENCES resumes (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS resume_certifications (
  id            BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  resume_id     BIGINT UNSIGNED NOT NULL,
  name          VARCHAR(200) NOT NULL,
  issuer        VARCHAR(200) NULL,
  issue_date    DATE NULL,
  credential_url VARCHAR(300) NULL,
  description   TEXT NULL,
  display_order INT NOT NULL DEFAULT 0,
  KEY idx_resume_certifications_resume (resume_id),
  CONSTRAINT fk_resume_certifications_resume FOREIGN KEY (resume_id) REFERENCES resumes (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS resume_achievements (
  id           BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  resume_id    BIGINT UNSIGNED NOT NULL,
  title        VARCHAR(200) NOT NULL,
  description  TEXT NULL,
  date         DATE NULL,
  display_order INT NOT NULL DEFAULT 0,
  KEY idx_resume_achievements_resume (resume_id),
  CONSTRAINT fk_resume_achievements_resume FOREIGN KEY (resume_id) REFERENCES resumes (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS resume_analysis (
  id             BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  resume_id      BIGINT UNSIGNED NOT NULL,
  overall_score  TINYINT UNSIGNED NOT NULL,
  ats_score      TINYINT UNSIGNED NOT NULL,
  content_score  TINYINT UNSIGNED NOT NULL,
  formatting_score  TINYINT UNSIGNED NOT NULL,
  skills_score   TINYINT UNSIGNED NOT NULL,
  experience_score  TINYINT UNSIGNED NOT NULL,
  education_score   TINYINT UNSIGNED NOT NULL,
  project_score  TINYINT UNSIGNED NOT NULL,
  keyword_score  TINYINT UNSIGNED NOT NULL,
  summary_score  TINYINT UNSIGNED NOT NULL,
  contact_score  TINYINT UNSIGNED NOT NULL,
  ai_enabled     TINYINT(1) NOT NULL DEFAULT 0,
  analysis_text  TEXT NULL,
  matched_keywords TEXT NULL,
  missing_keywords TEXT NULL,
  missing_skills TEXT NULL,
  suggestions    TEXT NULL,
  strengths      TEXT NULL,
  weaknesses     TEXT NULL,
  analyzed_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_resume_analysis_resume (resume_id, analyzed_at),
  CONSTRAINT fk_resume_analysis_resume FOREIGN KEY (resume_id) REFERENCES resumes (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS resume_versions (
  id             BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  resume_id      BIGINT UNSIGNED NOT NULL,
  version_number INT NOT NULL,
  snapshot_json  MEDIUMTEXT NOT NULL,
  created_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_resume_versions_resume (resume_id),
  CONSTRAINT fk_resume_versions_resume FOREIGN KEY (resume_id) REFERENCES resumes (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS resume_files (
  id                BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  resume_id         BIGINT UNSIGNED NOT NULL,
  original_filename VARCHAR(255) NOT NULL,
  stored_filename   VARCHAR(255) NOT NULL,
  content_type      VARCHAR(120) NOT NULL,
  file_size         BIGINT UNSIGNED NOT NULL,
  storage_path      VARCHAR(500) NOT NULL,
  extracted_text    MEDIUMTEXT NULL,
  created_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_resume_files_resume (resume_id),
  CONSTRAINT fk_resume_files_resume FOREIGN KEY (resume_id) REFERENCES resumes (id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- Placement readiness (written by the placement module, Part 10. The
-- placement hub recomputes the score deterministically from the existing
-- modules and persists the snapshot here so the dashboard and AI Mentor
-- always show the same value).
CREATE TABLE IF NOT EXISTS placement_readiness (
  id                 BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id            BIGINT UNSIGNED NOT NULL UNIQUE,
  overall            TINYINT UNSIGNED NOT NULL DEFAULT 0,
  dsa                TINYINT UNSIGNED NOT NULL DEFAULT 0,
  core_cs            TINYINT UNSIGNED NOT NULL DEFAULT 0,
  resume_score       TINYINT UNSIGNED NOT NULL DEFAULT 0,
  interview          TINYINT UNSIGNED NOT NULL DEFAULT 0,
  communication      TINYINT UNSIGNED NOT NULL DEFAULT 0,
  -- Part 10: readiness components (weighted, deterministic).
  coding_score       TINYINT UNSIGNED NOT NULL DEFAULT 0,
  skills_score       TINYINT UNSIGNED NOT NULL DEFAULT 0,
  roadmap_score      TINYINT UNSIGNED NOT NULL DEFAULT 0,
  projects_score     TINYINT UNSIGNED NOT NULL DEFAULT 0,
  consistency_score  TINYINT UNSIGNED NOT NULL DEFAULT 0,
  updated_at         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_placement_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- Achievements
CREATE TABLE IF NOT EXISTS achievements (
  id          BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  code        VARCHAR(50) NOT NULL UNIQUE,
  title       VARCHAR(150) NOT NULL,
  description VARCHAR(300) NOT NULL,
  icon        VARCHAR(50) NOT NULL DEFAULT '🏆'
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS user_achievements (
  id             BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id        BIGINT UNSIGNED NOT NULL,
  achievement_id BIGINT UNSIGNED NOT NULL,
  unlocked_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uq_user_achievement (user_id, achievement_id),
  CONSTRAINT fk_user_achievements_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_user_achievements_ach FOREIGN KEY (achievement_id) REFERENCES achievements (id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- Central activity feed
CREATE TABLE IF NOT EXISTS activities (
  id            BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id       BIGINT UNSIGNED NOT NULL,
  activity_type VARCHAR(50) NOT NULL,
  description   VARCHAR(300) NOT NULL,
  reference_id  BIGINT NULL,
  created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_activities_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Part 8: AI Mentor (conversations, messages, per-user daily usage)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS ai_conversations (
  id           BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id      BIGINT UNSIGNED NOT NULL,
  title        VARCHAR(150) NOT NULL,
  context_type ENUM('GENERAL','CAREER','STUDY','CODING','RESUME','ROADMAP','PLACEMENT') NOT NULL DEFAULT 'GENERAL',
  created_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_ai_conv_user_updated (user_id, updated_at),
  CONSTRAINT fk_ai_conv_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS ai_messages (
  id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  conversation_id BIGINT UNSIGNED NOT NULL,
  role            ENUM('USER','ASSISTANT','SYSTEM') NOT NULL,
  content         TEXT NOT NULL,
  created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_ai_msg_conv_created (conversation_id, created_at),
  CONSTRAINT fk_ai_msg_conv FOREIGN KEY (conversation_id) REFERENCES ai_conversations (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS ai_usage (
  id            BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id       BIGINT UNSIGNED NOT NULL,
  request_date  DATE NOT NULL,
  request_count INT NOT NULL DEFAULT 0,
  token_count   BIGINT NOT NULL DEFAULT 0,
  created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uq_ai_usage_user_date (user_id, request_date),
  CONSTRAINT fk_ai_usage_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Part 9: AI Mock Interview & Interview Coach
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS mock_interviews (
  id               BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id          BIGINT UNSIGNED NOT NULL,
  title            VARCHAR(200) NOT NULL,
  interview_type   ENUM('TECHNICAL','HR','BEHAVIORAL','CODING','SYSTEM_DESIGN','PROJECT','MIXED') NOT NULL,
  role             VARCHAR(200) NOT NULL,
  company          VARCHAR(200) NULL,
  difficulty       ENUM('BEGINNER','INTERMEDIATE','ADVANCED') NOT NULL DEFAULT 'INTERMEDIATE',
  total_questions  INT NOT NULL,
  current_question INT NOT NULL DEFAULT 0,
  status           ENUM('CREATED','IN_PROGRESS','COMPLETED','ABANDONED','TIMEOUT') NOT NULL DEFAULT 'CREATED',
  overall_score    TINYINT UNSIGNED NULL,
  readiness        VARCHAR(40) NULL,
  started_at       DATETIME NULL,
  completed_at     DATETIME NULL,
  created_at       TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at       TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_mock_interviews_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  INDEX idx_interviews_user_created (user_id, created_at),
  INDEX idx_interviews_status (status)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS interview_questions (
  id                BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  interview_id      BIGINT UNSIGNED NOT NULL,
  question_number   INT NOT NULL,
  question_text     MEDIUMTEXT NOT NULL,
  question_type     ENUM('TECHNICAL','BEHAVIORAL','HR','CODING','SYSTEM_DESIGN','PROJECT','FOLLOW_UP') NOT NULL,
  difficulty        VARCHAR(20) NULL,
  topic             VARCHAR(120) NULL,
  expected_concepts TEXT NULL,
  problem_id        BIGINT UNSIGNED NULL,
  created_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uq_interview_question_number (interview_id, question_number),
  INDEX idx_questions_interview (interview_id),
  CONSTRAINT fk_questions_interview FOREIGN KEY (interview_id) REFERENCES mock_interviews (id) ON DELETE CASCADE,
  CONSTRAINT fk_questions_problem FOREIGN KEY (problem_id) REFERENCES coding_problems (id) ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS interview_answers (
  id            BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  question_id   BIGINT UNSIGNED NOT NULL,
  user_id       BIGINT UNSIGNED NOT NULL,
  answer_text   MEDIUMTEXT NOT NULL,
  answer_source ENUM('TEXT','VOICE','CODE') NOT NULL DEFAULT 'TEXT',
  submitted_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uq_answer_question (question_id),
  INDEX idx_answers_user (user_id),
  CONSTRAINT fk_answers_question FOREIGN KEY (question_id) REFERENCES interview_questions (id) ON DELETE CASCADE,
  CONSTRAINT fk_answers_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS interview_feedback (
  id                       BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  answer_id                BIGINT UNSIGNED NOT NULL,
  technical_score          TINYINT UNSIGNED NULL,
  communication_score      TINYINT UNSIGNED NULL,
  relevance_score          TINYINT UNSIGNED NULL,
  clarity_score            TINYINT UNSIGNED NULL,
  confidence_score         TINYINT UNSIGNED NULL,
  structure_score          TINYINT UNSIGNED NULL,
  overall_score            TINYINT UNSIGNED NOT NULL,
  strengths                TEXT NULL,
  weaknesses               TEXT NULL,
  improvement_suggestions  TEXT NULL,
  ai_feedback              TEXT NOT NULL,
  created_at               TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uq_feedback_answer (answer_id),
  CONSTRAINT fk_feedback_answer FOREIGN KEY (answer_id) REFERENCES interview_answers (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS interview_scores (
  id                  BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  interview_id        BIGINT UNSIGNED NOT NULL,
  technical_score     TINYINT UNSIGNED NULL,
  communication_score TINYINT UNSIGNED NULL,
  behavioral_score    TINYINT UNSIGNED NULL,
  coding_score        TINYINT UNSIGNED NULL,
  overall_score       TINYINT UNSIGNED NOT NULL,
  readiness_score     TINYINT UNSIGNED NOT NULL,
  created_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uq_scores_interview (interview_id),
  CONSTRAINT fk_scores_interview FOREIGN KEY (interview_id) REFERENCES mock_interviews (id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- Part 9 migration: analytics need the interview's type, topic, owner and
-- completion time on the score row. Idempotent via information_schema check
-- (MySQL 8.0 does not support ADD COLUMN IF NOT EXISTS).
SET @has_user_id = (SELECT COUNT(*) FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'interview_scores' AND column_name = 'user_id');
SET @sql = IF(@has_user_id = 0,
  'ALTER TABLE interview_scores
     ADD COLUMN user_id BIGINT UNSIGNED NULL AFTER interview_id,
     ADD COLUMN interview_type ENUM(''TECHNICAL'',''HR'',''BEHAVIORAL'',''CODING'',''SYSTEM_DESIGN'',''PROJECT'',''MIXED'') NULL AFTER user_id,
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

-- ---------------------------------------------------------------------
-- Part 10: Placement Management (companies, drives, applications,
-- status history, interview rounds, offers, notifications, targets)
-- ---------------------------------------------------------------------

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

-- Configurable eligibility requirements per company (Part 10). Only
-- fields a student profile can actually provide are checked at runtime;
-- anything missing in the student profile yields UNKNOWN, never ELIGIBLE.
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

-- Placement notifications (Part 10, US-PLACE-15). Events are generated by
-- actual placement events (application submitted, status changed, round
-- scheduled, offer received). The activity feed (activities) is written
-- alongside for the dashboard timeline.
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

-- Student target companies (US-PLACE-14). The profile dream_company string
-- remains the free-text preference; this table links it to a real company
-- row when one exists (priority 1 = highest).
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

-- ---------------------------------------------------------------------
-- Opportunities marketplace and application command center (Parts 11/14/26)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS opportunities (
  id                    BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  title                 VARCHAR(200) NOT NULL,
  description           TEXT NULL,
  type                  ENUM('JOB','FULL_TIME','PART_TIME','CONTRACT','INTERNSHIP','APPRENTICESHIP','FREELANCE','HACKATHON','COMPETITION','SCHOLARSHIP','CERTIFICATION','OTHER') NOT NULL DEFAULT 'JOB',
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
  source                ENUM('INTERNAL','ADMIN','EXTERNAL_API','IMPORTED','DEMO','PARTNER') NOT NULL DEFAULT 'INTERNAL',
  source_opportunity_id VARCHAR(200) NULL,
  published_at          TIMESTAMP NULL,
  application_deadline  TIMESTAMP NULL,
  status                ENUM('ACTIVE','CLOSED','EXPIRED','DRAFT','ARCHIVED') NOT NULL DEFAULT 'DRAFT',
  created_at            TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at            TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_opportunities_source_external_id (source, source_opportunity_id),
  KEY idx_opportunities_type (type),
  KEY idx_opportunities_company (company_id),
  KEY idx_opportunities_status (status),
  KEY idx_opportunities_deadline (application_deadline),
  KEY idx_opportunities_location (location),
  KEY idx_opportunities_published (published_at),
  CONSTRAINT fk_opportunities_company FOREIGN KEY (company_id) REFERENCES companies (id) ON DELETE SET NULL
) ENGINE=InnoDB;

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
  CONSTRAINT fk_opportunity_requirements_opportunity FOREIGN KEY (opportunity_id) REFERENCES opportunities (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS saved_opportunities (
  id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id         BIGINT UNSIGNED NOT NULL,
  opportunity_id  BIGINT UNSIGNED NOT NULL,
  saved_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_saved_opportunities_user_opportunity (user_id, opportunity_id),
  KEY idx_saved_opportunities_user (user_id),
  KEY idx_saved_user_saved_at (user_id, saved_at),
  KEY idx_saved_opportunities_opportunity (opportunity_id),
  CONSTRAINT fk_saved_opportunities_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_saved_opportunities_opportunity FOREIGN KEY (opportunity_id) REFERENCES opportunities (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS opportunity_applications (
  id               BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id          BIGINT UNSIGNED NOT NULL,
  opportunity_id   BIGINT UNSIGNED NOT NULL,
  resume_id        BIGINT UNSIGNED NULL,
  status           ENUM('INTERESTED','APPLIED','ASSESSMENT','SHORTLISTED','INTERVIEW','OFFERED','SELECTED','REJECTED','WITHDRAWN') NOT NULL DEFAULT 'INTERESTED',
  applied_at       TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  last_updated_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  reviewed_at      TIMESTAMP NULL,
  withdrawn_at     TIMESTAMP NULL,
  notes            TEXT NULL,
  cover_letter     TEXT NULL,
  UNIQUE KEY uk_opportunity_applications_user_opportunity (user_id, opportunity_id),
  KEY idx_opportunity_applications_user (user_id),
  KEY idx_app_user_applied_at (user_id, applied_at),
  KEY idx_app_user_status_applied_at (user_id, status, applied_at),
  KEY idx_opportunity_applications_opportunity (opportunity_id),
  KEY idx_app_opp_applied_at (opportunity_id, applied_at),
  KEY idx_app_opp_status_applied_at (opportunity_id, status, applied_at),
  KEY idx_opportunity_applications_status (status),
  CONSTRAINT fk_opportunity_applications_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_opportunity_applications_opportunity FOREIGN KEY (opportunity_id) REFERENCES opportunities (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS opportunity_application_history (
  id                BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  application_id    BIGINT UNSIGNED NOT NULL,
  from_status       VARCHAR(30) NULL,
  to_status         VARCHAR(30) NOT NULL,
  notes             TEXT NULL,
  changed_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_opp_app_history_application (application_id),
  CONSTRAINT fk_opp_app_history_application FOREIGN KEY (application_id) REFERENCES opportunity_applications (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS opportunity_activity (
  id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id         BIGINT UNSIGNED NOT NULL,
  opportunity_id  BIGINT UNSIGNED NOT NULL,
  activity_type   ENUM('VIEWED','SAVED','APPLIED','REJECTED','OFFERED') NOT NULL,
  created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_opportunity_activity_user (user_id, created_at),
  KEY idx_opportunity_activity_opportunity (opportunity_id),
  KEY idx_opportunity_activity_user_opp (user_id, opportunity_id),
  CONSTRAINT fk_opportunity_activity_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_opportunity_activity_opportunity FOREIGN KEY (opportunity_id) REFERENCES opportunities (id) ON DELETE CASCADE
) ENGINE=InnoDB;
