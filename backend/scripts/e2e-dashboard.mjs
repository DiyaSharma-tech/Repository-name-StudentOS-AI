#!/usr/bin/env node
// StudentOS-AI E2E test suite - Part 3: Personalized Student Dashboard
// Run: node scripts/e2e-dashboard.mjs   (server must be running on 8081, DB seeded)
import { createRequire } from "node:module";
const require = createRequire("C:/Users/MSI PC/OneDrive/Desktop/Developement/Student AI/package.json");
const mysql = require("mysql2/promise");

const BASE = "http://localhost:8081";

let pass = 0, fail = 0;
const results = [];

function check(name, cond, extra = "") {
  if (cond) { pass++; results.push(`PASS  ${name}`); }
  else { fail++; results.push(`FAIL  ${name}  ${extra}`); }
}

async function req(method, path, { body, token } = {}) {
  const headers = {};
  if (body) headers["Content-Type"] = "application/json";
  if (token) headers["Authorization"] = `Bearer ${token}`;
  const res = await fetch(BASE + path, { method, headers, body: body ? JSON.stringify(body) : undefined });
  let json = null;
  try { json = await res.json(); } catch {}
  return { status: res.status, json };
}

async function login(email, password) {
  const r = await req("POST", "/api/auth/login", { body: { email, password } });
  if (r.status !== 200 || !r.json?.data?.accessToken) {
    throw new Error(`login failed for ${email}: ${r.status} ${JSON.stringify(r.json)}`);
  }
  return r.json.data.accessToken;
}

const db = () => mysql.createConnection({
  host: "localhost",
  port: 3306,
  user: "root",
  password: process.env.DB_PASSWORD,
  database: "studentos_ai",
});

const run = async () => {
  for (let i = 0; i < 40; i++) {
    try {
      const probe = await fetch(BASE + "/login.html");
      if (probe.status === 404 || probe.status === 200) break;
    } catch {
      await new Promise((res) => setTimeout(res, 2000));
    }
  }

  const tokenA = await login("a@student.com", "Password@123");
  const tokenB = await login("b@student.com", "Password@123");
  const tokenC = await login("c@student.com", "Password@123");

  // ---------- D1: authentication required ----------
  let r = await req("GET", "/api/dashboard");
  check("D1 unauthenticated dashboard -> 401", r.status === 401, `${r.status}`);

  // ---------- D2: Student A full dashboard ----------
  r = await req("GET", "/api/dashboard", { token: tokenA });
  const d = r.json?.data;
  check("D2a authenticated dashboard -> 200 + success", r.status === 200 && r.json?.success, JSON.stringify(r.json));

  // student identity
  check("D2b student identity (A)", d?.student?.id === 1 && d.student.name === "Student A" && d.student.careerGoal === "Software Developer" && d.student.college === "Adamas University", JSON.stringify(d?.student));

  // resume
  check("D2c resume summary (82 / 78, available)", d?.resume?.available === true && d.resume.score === 82 && d.resume.atsScore === 78, JSON.stringify(d?.resume));

  // learning: 17/28 = 61% (shared classroom calculation), subjects in display order
  check("D2d learning progress (17/28 = 61%)", d?.learning?.overallProgress === 61 && d.learning.completedTopics === 17 && d.learning.totalTopics === 28, JSON.stringify(d?.learning));
  check("D2e subject bars ordered DBMS/Java/DSA", JSON.stringify(d?.learning?.subjects) === JSON.stringify([{ name: "DBMS", progress: 80 }, { name: "Java", progress: 60 }, { name: "DSA", progress: 38 }]), JSON.stringify(d?.learning?.subjects));

  // coding: 35 solved, 13 attempted, 1125 coding + 260 classroom = 1385 xp, level 6, streak 7
  check("D2f coding summary (35/13/1385/L6/streak7)", d?.coding?.problemsSolved === 35 && d.coding.problemsAttempted === 13 && d.coding.xp === 1385 && d.coding.level === 6 && d.coding.currentStreak === 7, JSON.stringify(d?.coding));

  // roadmap: 12/25 = 48%, current "Advanced DSA", next "System Design Basics"
  check("D2g roadmap (12/25 = 48%, Full-Stack)", d?.roadmap?.hasRoadmap === true && d.roadmap.roadmapName === "Full-Stack Developer Roadmap" && d.roadmap.overallProgress === 48 && d.roadmap.completedMilestones === 12 && d.roadmap.totalMilestones === 25, JSON.stringify(d?.roadmap));
  check("D2h current + next milestone", d?.roadmap?.currentMilestone?.title === "Advanced DSA" && d.roadmap.currentMilestone?.status === "IN_PROGRESS" && d.roadmap.nextMilestone?.title === "System Design Basics", JSON.stringify(d?.roadmap?.currentMilestone) + " | " + JSON.stringify(d?.roadmap?.nextMilestone));

  // placement readiness
  check("D2i placement readiness (67/72/65/78/55/60)", d?.placement?.available === true && d.placement.overall === 67 && d.placement.dsa === 72 && d.placement.coreCs === 65 && d.placement.resumeScore === 78 && d.placement.interview === 55 && d.placement.communication === 60, JSON.stringify(d?.placement));

  // achievements: 4 for A
  check("D2j achievements (4 unlocked for A)", Array.isArray(d?.achievements) && d.achievements.length === 4 && d.achievements.some((a) => a.title === "10 Problems Solved"), JSON.stringify(d?.achievements));

  // activity: newest 5 of 6
  check("D2k recent activity (top 5)", Array.isArray(d?.recentActivity) && d.recentActivity.length === 5 && d.recentActivity[0].description === 'Solved "Two Sum" (Easy)', JSON.stringify(d?.recentActivity));

  // recommendations: profile+roadmap+learning rules for A
  check("D2l recommendations (3 for A, roadmap first)", Array.isArray(d?.recommendations) && d.recommendations.length === 3 && d.recommendations[0].type === "ROADMAP" && d.recommendations[0].title.includes("Advanced DSA"), JSON.stringify(d?.recommendations));

  // ---------- D3: query parameter tampering is ignored ----------
  r = await req("GET", "/api/dashboard?userId=2", { token: tokenA });
  check("D3 tampered ?userId=2 ignored (still A)", r.status === 200 && r.json?.data?.student?.id === 1, JSON.stringify(r.json?.data?.student));

  // ---------- D4: Student B isolation ----------
  r = await req("GET", "/api/dashboard", { token: tokenB });
  const db_ = r.json?.data;
  check("D4a B identity + resume absent", db_?.student?.id === 2 && db_.student.name === "Student B" && db_.resume?.available === false && db_.resume?.score === null, JSON.stringify(db_?.student) + " | " + JSON.stringify(db_?.resume));
  check("D4b B learning (3/28 = 11%)", db_?.learning?.overallProgress === 11 && db_.learning.completedTopics === 3 && db_.learning.totalTopics === 28, JSON.stringify(db_?.learning));
  check("D4c B coding (6/3/225/L1/streak2)", db_?.coding?.problemsSolved === 6 && db_.coding.problemsAttempted === 3 && db_.coding.xp === 225 && db_.coding.level === 1 && db_.coding.currentStreak === 2, JSON.stringify(db_?.coding));
  check("D4d B roadmap (Data Science, 4/10 = 40%)", db_?.roadmap?.hasRoadmap === true && db_.roadmap.roadmapName === "Data Science Roadmap" && db_.roadmap.completedMilestones === 4 && db_.roadmap.overallProgress === 40 && db_.roadmap.currentMilestone?.title === "Statistics for DS", JSON.stringify(db_?.roadmap));
  check("D4e B placement (overall 42) + 2 achievements", db_?.placement?.available === true && db_.placement.overall === 42 && db_.achievements?.length === 2, JSON.stringify(db_?.placement) + " | " + JSON.stringify(db_?.achievements));
  check("D4f B recommendations >= 4", Array.isArray(db_?.recommendations) && db_.recommendations.length >= 4, JSON.stringify(db_?.recommendations));

  // ---------- D5: Student C empty-state defaults ----------
  r = await req("GET", "/api/dashboard", { token: tokenC });
  const dc = r.json?.data;
  check("D5a C empty dashboard -> 200 with defaults", r.status === 200 && dc?.student?.id === 3 && dc.resume?.available === false && dc.learning?.overallProgress === 0 && dc.learning.completedTopics === 0 && dc.learning.totalTopics === 28 && dc.coding?.problemsSolved === 0 && dc.coding.xp === 0 && dc.coding.level === 1 && dc.coding.currentStreak === 0 && dc.roadmap?.hasRoadmap === false && dc.placement?.available === false && dc.achievements?.length === 0 && dc.recentActivity?.length === 0, JSON.stringify(dc));
  check("D5b C recommendations (PROFILE/ROADMAP/LEARNING/CODING/RESUME)", Array.isArray(dc?.recommendations) && dc.recommendations.length === 5 && dc.recommendations[0].type === "PROFILE", JSON.stringify(dc?.recommendations));

  // ---------- D6: mutation test (data changes reflect live) ----------
  const conn = await db();
  let xpRowId = null;
  try {
    await conn.query(
      "INSERT INTO coding_submissions (user_id, problem_name, difficulty, status, xp_earned) VALUES (1, 'E2E Mutation Probe', 'MEDIUM', 'SOLVED', 30)"
    );
    const [xpInsert] = await conn.query(
      "INSERT INTO xp_transactions (user_id, amount, source) VALUES (1, 30, 'CODING_SOLVED')"
    );
    xpRowId = xpInsert.insertId;
    // classroom mutation goes through the real API (single source of truth)
    await req("POST", "/api/classroom/topics/10/complete", { token: tokenA });

    r = await req("GET", "/api/dashboard", { token: tokenA });
    const dm = r.json?.data;
    check("D6a solved 35 -> 36 after insert", dm?.coding?.problemsSolved === 36, JSON.stringify(dm?.coding));
    check("D6b xp 1385 +30 probe +30 topic10 = 1445 after mutations", dm?.coding?.xp === 1445 && dm.coding.level === 6, JSON.stringify(dm?.coding));
    check("D6c completed 17 -> 18 (64%)", dm?.learning?.completedTopics === 18 && dm.learning.overallProgress === 64, JSON.stringify(dm?.learning));
  } finally {
    await conn.query("DELETE FROM coding_submissions WHERE problem_name = 'E2E Mutation Probe'");
    await conn.query(`DELETE FROM xp_transactions WHERE id = ${xpRowId}`);
    await conn.query("DELETE FROM topic_progress WHERE user_id = 1 AND topic_id = 10");
    await conn.query("DELETE FROM xp_transactions WHERE user_id = 1 AND source = 'TOPIC_COMPLETED' AND reference_id = 10");
    await conn.query("DELETE FROM activities WHERE user_id = 1 AND activity_type = 'TOPIC_COMPLETED' AND reference_id = 10");
    await conn.query("DELETE FROM user_achievements WHERE user_id = 1 AND achievement_id = (SELECT id FROM achievements WHERE code = 'FIRST_CLASSROOM_TOPIC')");
    await conn.query("DELETE FROM activities WHERE user_id = 1 AND activity_type = 'ACHIEVEMENT' AND reference_id = (SELECT id FROM achievements WHERE code = 'FIRST_CLASSROOM_TOPIC')");
    await conn.end();
  }

  r = await req("GET", "/api/dashboard", { token: tokenA });
  const dr = r.json?.data;
  check("D6d dashboard restored after cleanup", dr?.coding?.problemsSolved === 35 && dr.coding.xp === 1385 && dr.learning.completedTopics === 17, JSON.stringify(dr?.coding) + " | " + JSON.stringify(dr?.learning));

  // ---------- report ----------
  console.log("\n=== Dashboard E2E Results ===");
  for (const line of results) console.log(line);
  console.log(`\n${pass} passed, ${fail} failed`);
  process.exit(fail === 0 ? 0 : 1);
};

run().catch((err) => {
  console.error(err);
  process.exit(1);
});
