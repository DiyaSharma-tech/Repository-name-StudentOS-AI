-- STUDENTOS-AI - USER STORY 41 ACADEMIC COMMAND CENTER

CREATE TABLE IF NOT EXISTS academic_semesters (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  name VARCHAR(120) NOT NULL,
  academic_year VARCHAR(40) NOT NULL,
  start_date DATE NULL,
  end_date DATE NULL,
  status ENUM('UPCOMING','ACTIVE','COMPLETED','ARCHIVED') NOT NULL DEFAULT 'ACTIVE',
  attendance_threshold INT NULL,
  grade_method VARCHAR(80) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NULL ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_academic_semesters_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  CONSTRAINT ck_academic_semester_threshold CHECK (attendance_threshold IS NULL OR attendance_threshold BETWEEN 1 AND 100),
  CONSTRAINT ck_academic_semester_dates CHECK (end_date IS NULL OR start_date IS NULL OR end_date >= start_date),
  CONSTRAINT uk_academic_semester_user_name_year UNIQUE (user_id, name, academic_year)
);

CREATE TABLE IF NOT EXISTS academic_subjects (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  semester_id BIGINT NOT NULL,
  code VARCHAR(40) NOT NULL,
  name VARCHAR(160) NOT NULL,
  credits INT NOT NULL DEFAULT 0,
  faculty VARCHAR(160) NULL,
  description TEXT NULL,
  status ENUM('ACTIVE','COMPLETED','ARCHIVED') NOT NULL DEFAULT 'ACTIVE',
  grade VARCHAR(10) NULL,
  grade_point DECIMAL(4,2) NULL,
  classroom_subject_id BIGINT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NULL ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_academic_subjects_semester FOREIGN KEY (semester_id) REFERENCES academic_semesters(id) ON DELETE CASCADE,
  CONSTRAINT ck_academic_subject_credits CHECK (credits >= 0),
  CONSTRAINT ck_academic_subject_grade_point CHECK (grade_point IS NULL OR grade_point BETWEEN 0 AND 10),
  CONSTRAINT uk_academic_subject_semester_code UNIQUE (semester_id, code)
);

CREATE TABLE IF NOT EXISTS academic_topics (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  subject_id BIGINT NOT NULL,
  unit_name VARCHAR(120) NULL,
  title VARCHAR(180) NOT NULL,
  parent_topic_id BIGINT NULL,
  status ENUM('NOT_STARTED','LEARNING','PRACTICING','MASTERED') NOT NULL DEFAULT 'NOT_STARTED',
  evidence TEXT NULL,
  display_order INT NOT NULL DEFAULT 0,
  CONSTRAINT fk_academic_topics_subject FOREIGN KEY (subject_id) REFERENCES academic_subjects(id) ON DELETE CASCADE,
  CONSTRAINT fk_academic_topics_parent FOREIGN KEY (parent_topic_id) REFERENCES academic_topics(id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS academic_attendance (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  subject_id BIGINT NOT NULL,
  classes_held INT NOT NULL DEFAULT 0,
  classes_attended INT NOT NULL DEFAULT 0,
  classes_missed INT NOT NULL DEFAULT 0,
  upcoming_classes INT NULL,
  threshold_override INT NULL,
  updated_at DATETIME NULL ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_academic_attendance_subject FOREIGN KEY (subject_id) REFERENCES academic_subjects(id) ON DELETE CASCADE,
  CONSTRAINT uk_academic_attendance_subject UNIQUE (subject_id),
  CONSTRAINT ck_academic_attendance_counts CHECK (classes_held >= 0 AND classes_attended >= 0 AND classes_missed >= 0 AND classes_attended <= classes_held AND classes_missed <= classes_held),
  CONSTRAINT ck_academic_attendance_future CHECK (upcoming_classes IS NULL OR upcoming_classes >= 0),
  CONSTRAINT ck_academic_attendance_threshold CHECK (threshold_override IS NULL OR threshold_override BETWEEN 1 AND 100)
);

CREATE TABLE IF NOT EXISTS academic_assessments (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  subject_id BIGINT NOT NULL,
  name VARCHAR(160) NOT NULL,
  type ENUM('QUIZ','ASSIGNMENT','MIDTERM','LAB','PROJECT','INTERNAL','END_SEMESTER','OTHER') NOT NULL DEFAULT 'OTHER',
  max_marks DECIMAL(8,2) NOT NULL,
  obtained_marks DECIMAL(8,2) NOT NULL,
  weight DECIMAL(5,2) NULL,
  assessment_date DATE NULL,
  topic_id BIGINT NULL,
  CONSTRAINT fk_academic_assessments_subject FOREIGN KEY (subject_id) REFERENCES academic_subjects(id) ON DELETE CASCADE,
  CONSTRAINT fk_academic_assessments_topic FOREIGN KEY (topic_id) REFERENCES academic_topics(id) ON DELETE SET NULL,
  CONSTRAINT ck_academic_assessment_marks CHECK (max_marks > 0 AND obtained_marks >= 0 AND obtained_marks <= max_marks),
  CONSTRAINT ck_academic_assessment_weight CHECK (weight IS NULL OR weight BETWEEN 0 AND 100)
);

CREATE TABLE IF NOT EXISTS academic_assignments (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  subject_id BIGINT NOT NULL,
  title VARCHAR(180) NOT NULL,
  description TEXT NULL,
  deadline DATE NULL,
  priority ENUM('LOW','MEDIUM','HIGH','CRITICAL') NOT NULL DEFAULT 'MEDIUM',
  status ENUM('TODO','IN_PROGRESS','COMPLETED','OVERDUE') NOT NULL DEFAULT 'TODO',
  submission_status VARCHAR(80) NULL,
  estimated_minutes INT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NULL ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_academic_assignments_subject FOREIGN KEY (subject_id) REFERENCES academic_subjects(id) ON DELETE CASCADE,
  CONSTRAINT ck_academic_assignment_minutes CHECK (estimated_minutes IS NULL OR estimated_minutes BETWEEN 5 AND 600)
);

CREATE TABLE IF NOT EXISTS academic_exams (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  subject_id BIGINT NOT NULL,
  name VARCHAR(180) NOT NULL,
  type ENUM('MIDTERM','END_SEMESTER','QUIZ','LAB','PRACTICAL','VIVA','OTHER') NOT NULL DEFAULT 'OTHER',
  exam_date DATE NULL,
  start_time TIME NULL,
  end_time TIME NULL,
  location VARCHAR(160) NULL,
  syllabus TEXT NULL,
  status ENUM('SCHEDULED','COMPLETED','CANCELLED') NOT NULL DEFAULT 'SCHEDULED',
  CONSTRAINT fk_academic_exams_subject FOREIGN KEY (subject_id) REFERENCES academic_subjects(id) ON DELETE CASCADE,
  CONSTRAINT ck_academic_exam_time CHECK (end_time IS NULL OR start_time IS NULL OR end_time >= start_time)
);

CREATE INDEX idx_academic_semesters_user_status ON academic_semesters(user_id, status);
CREATE INDEX idx_academic_subjects_semester ON academic_subjects(semester_id);
CREATE INDEX idx_academic_topics_subject ON academic_topics(subject_id);
CREATE INDEX idx_academic_assessments_subject_date ON academic_assessments(subject_id, assessment_date);
CREATE INDEX idx_academic_assignments_subject_deadline ON academic_assignments(subject_id, deadline);
CREATE INDEX idx_academic_exams_subject_date ON academic_exams(subject_id, exam_date);
