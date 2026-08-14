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
  last_login_at   TIMESTAMP     NULL DEFAULT NULL,
  INDEX idx_email (email),
  INDEX idx_phone (phone)
) ENGINE=InnoDB;
