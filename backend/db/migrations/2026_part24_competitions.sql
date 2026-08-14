CREATE TABLE IF NOT EXISTS competition_events (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  title VARCHAR(200) NOT NULL,
  organizer VARCHAR(180),
  description TEXT,
  event_type VARCHAR(40) NOT NULL,
  status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
  data_source VARCHAR(20) NOT NULL DEFAULT 'DATABASE',
  start_date DATE,
  registration_deadline DATE,
  team_formation_deadline DATE,
  problem_selection_deadline DATE,
  submission_deadline DATE,
  demo_date DATE,
  result_date DATE,
  location VARCHAR(180),
  mode VARCHAR(20),
  eligibility TEXT,
  min_team_size INT,
  max_team_size INT,
  skills JSON,
  technologies JSON,
  prize_info TEXT,
  official_url VARCHAR(500),
  rules TEXT,
  team_requirements TEXT,
  technology_requirements TEXT,
  submission_requirements JSON,
  resources JSON,
  allow_late_submission BOOLEAN NOT NULL DEFAULT FALSE,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_competitions_type (event_type),
  INDEX idx_competitions_status (status),
  INDEX idx_competitions_registration_deadline (registration_deadline),
  INDEX idx_competitions_submission_deadline (submission_deadline)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS competition_problem_statements (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  competition_id BIGINT UNSIGNED NOT NULL,
  title VARCHAR(200) NOT NULL,
  description TEXT,
  category VARCHAR(120),
  difficulty VARCHAR(60),
  requirements JSON,
  constraints_text TEXT,
  submission_requirements JSON,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_competition_problems_event (competition_id),
  CONSTRAINT fk_competition_problems_event FOREIGN KEY (competition_id) REFERENCES competition_events (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS competition_participations (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT UNSIGNED NOT NULL,
  competition_id BIGINT UNSIGNED NOT NULL,
  lifecycle_status VARCHAR(40) NOT NULL DEFAULT 'INTERESTED',
  saved BOOLEAN NOT NULL DEFAULT FALSE,
  team_id BIGINT UNSIGNED,
  project_id BIGINT UNSIGNED,
  problem_statement_id BIGINT UNSIGNED,
  submission_url VARCHAR(500),
  repository_url VARCHAR(500),
  demo_url VARCHAR(500),
  presentation_url VARCHAR(500),
  video_url VARCHAR(500),
  notes TEXT,
  submitted_at DATETIME,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_competition_participation_user_event (user_id, competition_id),
  INDEX idx_competition_participations_user (user_id),
  INDEX idx_competition_participations_competition (competition_id),
  INDEX idx_competition_participations_status (lifecycle_status),
  CONSTRAINT fk_competition_participations_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_competition_participations_event FOREIGN KEY (competition_id) REFERENCES competition_events (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS competition_teams (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(120) NOT NULL,
  competition_id BIGINT UNSIGNED NOT NULL,
  owner_id BIGINT UNSIGNED NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_competition_teams_event (competition_id),
  CONSTRAINT fk_competition_teams_event FOREIGN KEY (competition_id) REFERENCES competition_events (id) ON DELETE CASCADE,
  CONSTRAINT fk_competition_teams_owner FOREIGN KEY (owner_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS competition_team_members (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  team_id BIGINT UNSIGNED NOT NULL,
  user_id BIGINT UNSIGNED NOT NULL,
  role VARCHAR(40) NOT NULL DEFAULT 'OTHER',
  status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
  joined_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_competition_team_user (team_id, user_id),
  INDEX idx_competition_team_members_user (user_id),
  CONSTRAINT fk_competition_team_members_team FOREIGN KEY (team_id) REFERENCES competition_teams (id) ON DELETE CASCADE,
  CONSTRAINT fk_competition_team_members_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS competition_team_invitations (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  team_id BIGINT UNSIGNED NOT NULL,
  inviter_user_id BIGINT UNSIGNED NOT NULL,
  invitee_user_id BIGINT UNSIGNED NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_competition_invites_invitee (invitee_user_id),
  INDEX idx_competition_invites_team (team_id),
  CONSTRAINT fk_competition_invites_team FOREIGN KEY (team_id) REFERENCES competition_teams (id) ON DELETE CASCADE,
  CONSTRAINT fk_competition_invites_inviter FOREIGN KEY (inviter_user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_competition_invites_invitee FOREIGN KEY (invitee_user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB;

ALTER TABLE portfolio_projects
  ADD COLUMN competition_id BIGINT UNSIGNED NULL,
  ADD COLUMN competition_team_id BIGINT UNSIGNED NULL,
  ADD COLUMN competition_problem_statement_id BIGINT UNSIGNED NULL,
  ADD INDEX idx_portfolio_projects_competition (competition_id),
  ADD INDEX idx_portfolio_projects_competition_team (competition_team_id);
