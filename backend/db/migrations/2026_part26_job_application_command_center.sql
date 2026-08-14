-- Part 26 migration: User Story 40 opportunity/application command center.
-- Idempotent enum widening for MySQL deployments.

ALTER TABLE opportunities
  MODIFY type ENUM('JOB','FULL_TIME','PART_TIME','CONTRACT','INTERNSHIP','APPRENTICESHIP','FREELANCE',
                   'HACKATHON','COMPETITION','SCHOLARSHIP','CERTIFICATION','OTHER')
    NOT NULL DEFAULT 'JOB';

ALTER TABLE opportunities
  MODIFY source ENUM('INTERNAL','ADMIN','EXTERNAL_API','IMPORTED','DEMO','PARTNER')
    NOT NULL DEFAULT 'INTERNAL';

ALTER TABLE opportunity_applications
  MODIFY status ENUM('INTERESTED','APPLIED','ASSESSMENT','SHORTLISTED','INTERVIEW',
                     'OFFERED','SELECTED','REJECTED','WITHDRAWN')
    NOT NULL DEFAULT 'INTERESTED';
