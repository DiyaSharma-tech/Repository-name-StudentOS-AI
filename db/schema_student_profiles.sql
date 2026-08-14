USE studentos_ai;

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
  created_at         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_student_profiles_user
    FOREIGN KEY (user_id) REFERENCES users (id)
    ON DELETE CASCADE
) ENGINE=InnoDB;
