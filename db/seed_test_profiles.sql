USE studentos_ai;

-- Idempotent test seed: Student A (with profile), Student B (with profile), Student C (no profile)
-- Password for all three: Password@123

DELETE FROM student_profiles;
DELETE FROM users WHERE email IN ('a@student.com', 'b@student.com', 'c@student.com');

INSERT INTO users (name, email, phone, password_hash) VALUES
  ('Student A', 'a@student.com', '+919810000001', '$2a$10$ICXoLjmhfUtxHR4VefhslONdhWbXRPe1PtxzVTI08Nw7k.LzPd/H2'),
  ('Student B', 'b@student.com', '+919810000002', '$2a$10$ICXoLjmhfUtxHR4VefhslONdhWbXRPe1PtxzVTI08Nw7k.LzPd/H2'),
  ('Student C', 'c@student.com', '+919810000003', '$2a$10$ICXoLjmhfUtxHR4VefhslONdhWbXRPe1PtxzVTI08Nw7k.LzPd/H2');

INSERT INTO student_profiles
  (user_id, college, department, branch, semester, section, skills, interests, favorite_subjects, weak_subjects, career_goal, dream_company, github_url, linkedin_url)
SELECT u.id, 'Adamas University', 'Computer Science', 'CSE', 5, 'A',
       JSON_ARRAY('Java', 'Python', 'SQL'),
       JSON_ARRAY('AI', 'Web Development'),
       JSON_ARRAY('DBMS', 'Java'),
       JSON_ARRAY('Operating Systems'),
       'Software Developer', 'Google',
       'https://github.com/studenta', 'https://linkedin.com/in/studenta'
FROM users u WHERE u.email = 'a@student.com';

INSERT INTO student_profiles
  (user_id, college, department, branch, semester, section, skills, interests, favorite_subjects, weak_subjects, career_goal, dream_company, github_url, linkedin_url)
SELECT u.id, 'Jadavpur University', 'Electronics', 'ECE', 'B', '6',
       JSON_ARRAY('C++', 'MATLAB'),
       JSON_ARRAY('Robotics', 'IoT'),
       JSON_ARRAY('Signal Processing', 'C++'),
       JSON_ARRAY('Data Structures'),
       'Embedded Systems Engineer', 'Texas Instruments',
       'https://github.com/studentb', 'https://linkedin.com/in/studentb'
FROM users u WHERE u.email = 'b@student.com';
