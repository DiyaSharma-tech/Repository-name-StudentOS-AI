import { createRequire } from 'module';
import { readFileSync } from 'fs';
import { join, dirname } from 'path';
import { fileURLToPath } from 'url';

const require = createRequire('C:/Users/MSI PC/OneDrive/Desktop/Developement/Student AI/package.json');
const mysql = require('mysql2/promise');

const dbDir = join(dirname(fileURLToPath(import.meta.url)), '..', 'db');

async function main() {
  const conn = await mysql.createConnection({
    host: 'localhost',
    port: 3306,
    user: 'root',
    password: process.env.DB_PASSWORD,
    multipleStatements: true,
    charset: 'utf8mb4',
  });
  try {
    // Part 4 reshaped / new tables: drop so schema.sql recreates them
    // (subjects & topic_progress changed shape; xp_transactions gained reference_id).
    // Part 5: roadmaps/milestones gained columns; roadmap_resources is new.
    // Part 6: coding arena tables new/reshaped (submissions & progress changed shape).
    // Part 7: resume builder tables new/reshaped (resumes changed shape).
    // Part 8: AI mentor tables new.
    // Part 9: AI mock interview tables new.
    await conn.query(`
      USE studentos_ai;
      SET FOREIGN_KEY_CHECKS = 0;
      DROP TABLE IF EXISTS interview_feedback;
      DROP TABLE IF EXISTS interview_answers;
      DROP TABLE IF EXISTS interview_scores;
      DROP TABLE IF EXISTS interview_questions;
      DROP TABLE IF EXISTS mock_interviews;
      DROP TABLE IF EXISTS ai_messages;
      DROP TABLE IF EXISTS ai_conversations;
      DROP TABLE IF EXISTS ai_usage;
      DROP TABLE IF EXISTS resume_files;
      DROP TABLE IF EXISTS resume_versions;
      DROP TABLE IF EXISTS resume_analysis;
      DROP TABLE IF EXISTS resume_achievements;
      DROP TABLE IF EXISTS resume_certifications;
      DROP TABLE IF EXISTS resume_skills;
      DROP TABLE IF EXISTS resume_projects;
      DROP TABLE IF EXISTS resume_experience;
      DROP TABLE IF EXISTS resume_education;
      DROP TABLE IF EXISTS resumes;
      DROP TABLE IF EXISTS coding_activity_days;
      DROP TABLE IF EXISTS coding_topic_progress;
      DROP TABLE IF EXISTS user_coding_progress;
      DROP TABLE IF EXISTS coding_test_cases;
      DROP TABLE IF EXISTS coding_languages;
      DROP TABLE IF EXISTS coding_submissions;
      DROP TABLE IF EXISTS coding_problems;
      DROP TABLE IF EXISTS coding_progress;
      DROP TABLE IF EXISTS learning_resources;
      DROP TABLE IF EXISTS topics;
      DROP TABLE IF EXISTS topic_progress;
      DROP TABLE IF EXISTS subjects;
      DROP TABLE IF EXISTS xp_transactions;
      DROP TABLE IF EXISTS roadmap_resources;
      DROP TABLE IF EXISTS roadmap_milestones;
      DROP TABLE IF EXISTS roadmaps;
      SET FOREIGN_KEY_CHECKS = 1;`);
    for (const file of ['schema.sql', 'seed.sql']) {
      const sql = readFileSync(join(dbDir, file), 'utf8');
      await conn.query(sql);
      console.log(`applied ${file}`);
    }
    const [counts] = await conn.query(`
      SELECT (SELECT COUNT(*) FROM users) AS users,
             (SELECT COUNT(*) FROM student_profiles) AS profiles,
             (SELECT COUNT(*) FROM subjects) AS subjects,
             (SELECT COUNT(*) FROM topics) AS topics,
             (SELECT COUNT(*) FROM learning_resources) AS resources,
             (SELECT COUNT(*) FROM topic_progress) AS progress,
             (SELECT COUNT(*) FROM coding_submissions) AS submissions,
             (SELECT COUNT(*) FROM xp_transactions) AS xp,
             (SELECT COUNT(*) FROM coding_problems) AS problems,
             (SELECT COUNT(*) FROM coding_test_cases) AS test_cases,
             (SELECT COUNT(*) FROM user_coding_progress) AS problem_progress,
             (SELECT COUNT(*) FROM coding_activity_days) AS activity_days,
             (SELECT COUNT(*) FROM roadmaps) AS roadmaps,
             (SELECT COUNT(*) FROM roadmap_milestones) AS milestones,
             (SELECT COUNT(*) FROM roadmap_resources) AS roadmap_resources,
             (SELECT COUNT(*) FROM resumes) AS resumes,
             (SELECT COUNT(*) FROM resume_education) AS resume_education,
             (SELECT COUNT(*) FROM resume_experience) AS resume_experience,
             (SELECT COUNT(*) FROM resume_projects) AS resume_projects,
             (SELECT COUNT(*) FROM resume_skills) AS resume_skills,
             (SELECT COUNT(*) FROM resume_certifications) AS resume_certifications,
             (SELECT COUNT(*) FROM resume_achievements) AS resume_achievements,
             (SELECT COUNT(*) FROM resume_analysis) AS resume_analysis,
             (SELECT COUNT(*) FROM resume_versions) AS resume_versions,
             (SELECT COUNT(*) FROM placement_readiness) AS placement,
             (SELECT COUNT(*) FROM achievements) AS achievements,
             (SELECT COUNT(*) FROM user_achievements) AS unlocks,
             (SELECT COUNT(*) FROM activities) AS activities,
             (SELECT COUNT(*) FROM ai_conversations) AS ai_conversations,
             (SELECT COUNT(*) FROM ai_messages) AS ai_messages,
             (SELECT COUNT(*) FROM ai_usage) AS ai_usage,
             (SELECT COUNT(*) FROM mock_interviews) AS mock_interviews,
             (SELECT COUNT(*) FROM interview_questions) AS interview_questions,
             (SELECT COUNT(*) FROM interview_answers) AS interview_answers,
             (SELECT COUNT(*) FROM interview_feedback) AS interview_feedback,
             (SELECT COUNT(*) FROM interview_scores) AS interview_scores`);
    console.log('row counts:', counts[0]);
  } finally {
    await conn.end();
  }
}

main().catch((err) => {
  console.error(err);
  process.exit(1);
});
