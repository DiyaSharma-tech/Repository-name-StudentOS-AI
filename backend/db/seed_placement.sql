-- =====================================================================
-- Placement seed data (companies, requirements, drives, applications)
-- Run AFTER 2026_part10_placement.sql and seed.sql.
-- Idempotent: clears placement tables first (safe - placement data is
-- derived/dev data).
-- =====================================================================

USE studentos_ai;

SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE student_target_companies;
TRUNCATE TABLE placement_notifications;
TRUNCATE TABLE placement_offers;
TRUNCATE TABLE placement_interview_rounds;
TRUNCATE TABLE application_status_history;
TRUNCATE TABLE placement_applications;
TRUNCATE TABLE placement_drives;
TRUNCATE TABLE company_requirements;
TRUNCATE TABLE companies;
SET FOREIGN_KEY_CHECKS = 1;

-- ---------------------------------------------------------------------
-- Companies
-- ---------------------------------------------------------------------
INSERT INTO companies (id, name, description, industry, website, location, company_size, logo_url, active) VALUES
  (1, 'TechNova Solutions', 'Product engineering company building SaaS for education and fintech.', 'Technology', 'https://technova.example.com', 'Bengaluru', '500-1000', NULL, TRUE),
  (2, 'CloudPeak Systems', 'Cloud infrastructure and DevOps platform company.', 'Cloud Computing', 'https://cloudpeak.example.com', 'Hyderabad', '1000-5000', NULL, TRUE),
  (3, 'DataForge Analytics', 'Data engineering and ML services for retail and logistics.', 'Data & AI', 'https://dataforge.example.com', 'Pune', '100-500', NULL, TRUE),
  (4, 'Inactive Corp', 'Deactivated test company - must never appear in listings.', 'Other', NULL, NULL, NULL, NULL, FALSE);

INSERT INTO company_requirements (id, company_id, minimum_cgpa, maximum_backlogs, required_degree, required_branch, minimum_experience, required_skills, preferred_skills, graduation_year, location) VALUES
  (1, 1, 7.00, 1, 'B.Tech', NULL, NULL,
   JSON_ARRAY('Java', 'Spring Boot', 'SQL'), JSON_ARRAY('Kubernetes', 'Docker'), 2027, 'Bengaluru'),
  (2, 2, 6.50, 2, 'B.Tech', NULL, NULL,
   JSON_ARRAY('Python', 'AWS', 'Linux'), JSON_ARRAY('Go', 'Terraform'), 2027, 'Hyderabad'),
  (3, 3, 7.50, 0, 'B.Tech', 'CSE', NULL,
   JSON_ARRAY('Python', 'Machine Learning', 'SQL'), JSON_ARRAY('Spark', 'Airflow'), 2026, 'Pune');

-- ---------------------------------------------------------------------
-- Placement drives
-- ---------------------------------------------------------------------
INSERT INTO placement_drives
  (id, company_id, title, role, description, location, drive_type, start_date, end_date, application_deadline,
   status, minimum_cgpa, maximum_backlogs, required_degree, required_branch, required_skills, salary_min, salary_max)
VALUES
  (1, 1, 'TechNova Campus Drive 2026', 'Software Engineer', 'Full-stack engineering role in our education SaaS platform.',
   'Bengaluru', 'ON_CAMPUS', '2026-09-01', '2026-09-03', '2026-08-25',
   'OPEN', 7.00, 1, 'B.Tech', NULL, JSON_ARRAY('Java', 'Spring Boot', 'SQL'), 8.00, 12.00),
  (2, 2, 'CloudPeak SDE Internship', 'Cloud Engineer (Intern)', 'Cloud platform intern working with AWS infrastructure.',
   'Hyderabad', 'OFF_CAMPUS', '2026-08-20', '2026-08-22', '2026-08-18',
   'OPEN', 6.50, 2, 'B.Tech', NULL, JSON_ARRAY('Python', 'AWS', 'Linux'), 4.00, 6.00),
  (3, 3, 'DataForge ML Engineer', 'Machine Learning Engineer', 'ML engineering role in retail demand forecasting.',
   'Pune', 'ON_CAMPUS', '2026-10-05', '2026-10-06', '2026-09-20',
   'UPCOMING', 7.50, 0, 'B.Tech', 'CSE', JSON_ARRAY('Python', 'Machine Learning', 'SQL'), 10.00, 15.00),
  (4, 1, 'TechNova Frontend Role', 'Frontend Engineer', 'React-based frontend engineering (closed past drive).',
   'Remote', 'REMOTE', '2026-03-01', '2026-03-02', '2026-02-20',
   'CLOSED', 6.00, 3, 'B.Tech', NULL, JSON_ARRAY('React', 'TypeScript'), 6.00, 9.00),
  (5, 2, 'CloudPeak 2025 Drive', 'DevOps Engineer', 'Completed 2025 batch drive.',
   'Hyderabad', 'ON_CAMPUS', '2025-08-01', '2025-08-03', '2025-07-20',
   'COMPLETED', 6.00, 2, 'B.Tech', NULL, JSON_ARRAY('Linux', 'CI/CD'), 7.00, 10.00);

-- ---------------------------------------------------------------------
-- Applications (students 1-3, from seed.sql)
-- ---------------------------------------------------------------------
INSERT INTO placement_applications (id, user_id, drive_id, status, applied_at, last_updated_at, notes) VALUES
  (1, 1, 1, 'APPLIED', NOW() - INTERVAL 3 DAY, NOW() - INTERVAL 3 DAY, NULL),
  (2, 1, 2, 'SHORTLISTED', NOW() - INTERVAL 10 DAY, NOW() - INTERVAL 2 DAY, NULL),
  (3, 2, 1, 'ASSESSMENT', NOW() - INTERVAL 6 DAY, NOW() - INTERVAL 1 DAY, NULL),
  (4, 3, 5, 'REJECTED', NOW() - INTERVAL 90 DAY, NOW() - INTERVAL 80 DAY, NULL);

INSERT INTO application_status_history (id, application_id, old_status, new_status, changed_at, notes) VALUES
  (1, 1, 'NOT_APPLIED', 'APPLIED', NOW() - INTERVAL 3 DAY, NULL),
  (2, 2, 'NOT_APPLIED', 'APPLIED', NOW() - INTERVAL 10 DAY, NULL),
  (3, 2, 'APPLIED', 'SHORTLISTED', NOW() - INTERVAL 2 DAY, 'Profile matches requirements'),
  (4, 3, 'NOT_APPLIED', 'APPLIED', NOW() - INTERVAL 6 DAY, NULL),
  (5, 3, 'APPLIED', 'ASSESSMENT', NOW() - INTERVAL 1 DAY, 'Online assessment scheduled'),
  (6, 4, 'NOT_APPLIED', 'APPLIED', NOW() - INTERVAL 90 DAY, NULL),
  (7, 4, 'APPLIED', 'REJECTED', NOW() - INTERVAL 80 DAY, 'Not selected in final shortlist');

INSERT INTO placement_interview_rounds (id, application_id, round_number, round_type, scheduled_at, status, result, feedback) VALUES
  (1, 3, 1, 'ONLINE_ASSESSMENT', NOW() + INTERVAL 2 DAY, 'SCHEDULED', NULL, NULL);

-- ---------------------------------------------------------------------
-- Target companies (student 1)
-- ---------------------------------------------------------------------
INSERT INTO student_target_companies (id, user_id, company_id, priority) VALUES
  (1, 1, 1, 1),
  (2, 1, 2, 2);
