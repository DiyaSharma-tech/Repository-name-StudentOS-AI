#!/usr/bin/env node
// StudentOS-AI E2E test suite - Part 4: Classroom / Learning Management System
// Run: node scripts/e2e-classroom.mjs   (server running on 8081, DB seeded)
import { createRequire } from "node:module";
const require = createRequire("C:/Users/MSI PC/OneDrive/Desktop/Developement/Student AI/package.json");
const mysql = require("mysql2/promise");
const crypto = require("crypto");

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

function b64url(obj) { return Buffer.from(JSON.stringify(obj)).toString("base64url"); }

function makeExpiredToken(sub) {
  const now = Math.floor(Date.now() / 1000);
  const header = b64url({ alg: "HS256", typ: "JWT" });
  const payload = b64url({ sub: String(sub), role: "STUDENT", iat: now - 3600, exp: now - 1800 });
  const data = `${header}.${payload}`;
  const sig = crypto.createHmac("sha256", "/II69M6woTwZJCmjBxMPDHE29ao415nNyOEbfwfKrFCyhK6sw7ZXy7YJe7qv7RlFnEtPDfv+VcTu1QiBYZkS7g==").update(data).digest("base64url");
  return `${data}.${sig}`;
}

const db = () => mysql.createConnection({
  host: process.env.DB_HOST || "localhost", port: Number(process.env.DB_PORT || 3306), user: process.env.DB_USERNAME || "root", password: process.env.DB_PASSWORD, database: process.env.DB_NAME || "studentos_ai",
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
  const conn = await db();

  const q = async (sql, params) => {
    const [rows] = await conn.query(sql, params);
    return rows;
  };

  let r = null;

  try {
    // ---------- C1: missing JWT -> 401 ----------
    r = await req("GET", "/api/classroom/subjects");
    check("C1 missing JWT -> 401", r.status === 401, `${r.status}`);

    // ---------- C2: subject listing (A) ----------
    r = await req("GET", "/api/classroom/subjects", { token: tokenA });
    const subs = r.json?.data;
    check("C2a subjects -> 200 + 3 subjects", r.status === 200 && Array.isArray(subs) && subs.length === 3, JSON.stringify(subs));
    check("C2b order DBMS, Java, DSA", subs?.[0]?.name === "DBMS" && subs?.[1]?.name === "Java" && subs?.[2]?.name === "DSA", JSON.stringify(subs?.map(s => s.name)));
    const dbms = subs?.find((s) => s.code === "DBMS");
    check("C2c DBMS 10 topics, 8 completed = 80%", dbms?.topicCount === 10 && dbms.completedTopics === 8 && dbms.progressPercentage === 80, JSON.stringify(dbms));
    const java = subs?.find((s) => s.code === "JAVA");
    check("C2d Java 10 topics, 6 completed = 60%", java?.topicCount === 10 && java.completedTopics === 6 && java.progressPercentage === 60, JSON.stringify(java));

    // ---------- C3: subject detail (A) ----------
    r = await req("GET", "/api/classroom/subjects/1", { token: tokenA });
    const sub = r.json?.data;
    check("C3a subject detail -> 200, DBMS", r.status === 200 && sub?.name === "DBMS" && sub.progressPercentage === 80 && sub.totalTopics === 10, JSON.stringify(sub));
    check("C3b topics ordered by display_order", sub?.topics?.length === 10 && sub.topics[0].title === "Introduction" && sub.topics[9].title === "Indexing", JSON.stringify(sub?.topics?.map(t => t.title)));
    check("C3c topic statuses mixed", sub?.topics[0].completed === true && sub.topics[8].completed === false && sub.topics[8].title === "Transactions", JSON.stringify(sub?.topics[8]));

    // ---------- C4: topic detail + resources ----------
    r = await req("GET", "/api/classroom/topics/6", { token: tokenA });
    const t6 = r.json?.data;
    check("C4a topic detail (Normalization)", r.status === 200 && t6?.title === "Normalization" && t6.subjectName === "DBMS" && t6.difficulty === "MEDIUM" && t6.estimatedMinutes === 45 && t6.completed === true, JSON.stringify(t6));
    check("C4b topic content present", typeof t6?.content === "string" && t6.content.includes("Normalization"), "content missing");
    check("C4c resources (2, https urls)", Array.isArray(t6?.resources) && t6.resources.length === 2 && t6.resources.every((res) => res.url.startsWith("https://")), JSON.stringify(t6?.resources));

    // ---------- C5/C6: 404s ----------
    r = await req("GET", "/api/classroom/topics/999999", { token: tokenA });
    check("C5 invalid topic -> 404", r.status === 404 && r.json?.message === "Topic not found", `${r.status} ${JSON.stringify(r.json)}`);
    r = await req("GET", "/api/classroom/subjects/999999", { token: tokenA });
    check("C6 invalid subject -> 404", r.status === 404 && r.json?.message === "Subject not found", `${r.status} ${JSON.stringify(r.json)}`);

    // ---------- C7: complete topic (A completes Indexing id=10, HARD, 30 XP) ----------
    r = await req("POST", "/api/classroom/topics/10/complete", { token: tokenA });
    const comp = r.json?.data;
    check("C7a complete topic -> 200 + xpEarned 30", r.status === 200 && comp?.completed === true && comp.alreadyCompleted === false && comp.xpEarned === 30, JSON.stringify(comp));
    const progRow = (await q("SELECT completed, progress_percentage, completed_at FROM topic_progress WHERE user_id = 1 AND topic_id = 10"))[0];
    check("C7b TopicProgress completed + 100 + completedAt", progRow?.completed === 1 && progRow.progress_percentage === 100 && progRow.completed_at != null, JSON.stringify(progRow));
    const xpRow = (await q("SELECT COUNT(*) AS n FROM xp_transactions WHERE user_id = 1 AND source = 'TOPIC_COMPLETED' AND reference_id = 10"))[0];
    check("C7c XP transaction recorded once", xpRow?.n === 1, `${xpRow?.n}`);
    const actRow = (await q("SELECT COUNT(*) AS n FROM activities WHERE user_id = 1 AND activity_type = 'TOPIC_COMPLETED' AND reference_id = 10"))[0];
    check("C7d activity TOPIC_COMPLETED recorded", actRow?.n === 1, `${actRow?.n}`);

    // ---------- C8: idempotency ----------
    r = await req("POST", "/api/classroom/topics/10/complete", { token: tokenA });
    const comp2 = r.json?.data;
    check("C8a repeat complete -> alreadyCompleted, 0 XP", r.status === 200 && comp2?.alreadyCompleted === true && comp2.xpEarned === 0, JSON.stringify(comp2));
    const xpCount2 = (await q("SELECT COUNT(*) AS n FROM xp_transactions WHERE user_id = 1 AND source = 'TOPIC_COMPLETED' AND reference_id = 10"))[0];
    const actCount2 = (await q("SELECT COUNT(*) AS n FROM activities WHERE user_id = 1 AND activity_type = 'TOPIC_COMPLETED' AND reference_id = 10"))[0];
    check("C8b no duplicate XP or activity", xpCount2?.n === 1 && actCount2?.n === 1, `xp=${xpCount2?.n} act=${actCount2?.n}`);
    r = await req("GET", "/api/dashboard", { token: tokenA });
    check("C8c dashboard xp 1385 -> 1415, level 6", r.json?.data?.coding?.xp === 1415 && r.json.data.coding.level === 6, JSON.stringify(r.json?.data?.coding));

    // ---------- C9: progress API ----------
    r = await req("GET", "/api/classroom/progress", { token: tokenA });
    const prog = r.json?.data;
    check("C9a overall 18/28 = 64%", prog?.overallProgress === 64 && prog.completedTopics === 18 && prog.totalTopics === 28, JSON.stringify(prog));
    const dbmsP = prog?.subjects?.find((s) => s.subjectId === 1);
    check("C9b DBMS 9/10 = 90%", dbmsP?.completedTopics === 9 && dbmsP.totalTopics === 10 && dbmsP.progressPercentage === 90, JSON.stringify(dbmsP));

    // ---------- C10: cross-user isolation (B unaffected) ----------
    r = await req("GET", "/api/classroom/topics/10", { token: tokenB });
    check("C10a B sees topic 10 incomplete", r.json?.data?.completed === false && r.json.data.progressPercentage === 0, JSON.stringify(r.json?.data));
    r = await req("GET", "/api/classroom/subjects", { token: tokenB });
    const dbmsB = r.json?.data?.find((s) => s.code === "DBMS");
    check("C10b B DBMS still 3/10 = 30%", dbmsB?.completedTopics === 3 && dbmsB.progressPercentage === 30, JSON.stringify(dbmsB));
    r = await req("GET", "/api/classroom/progress", { token: tokenB });
    check("C10c B overall 3/28 = 11%", r.json?.data?.overallProgress === 11 && r.json.data.completedTopics === 3, JSON.stringify(r.json?.data));

    // ---------- C11: tampered body userId ignored ----------
    await req("POST", "/api/classroom/topics/10/complete", { body: { userId: 2 }, token: tokenA });
    const aHas = (await q("SELECT COUNT(*) AS n FROM topic_progress WHERE user_id = 1 AND topic_id = 10"))[0];
    const bHas = (await q("SELECT COUNT(*) AS n FROM topic_progress WHERE user_id = 2 AND topic_id = 10"))[0];
    check("C11 completion bound to JWT user, request body ignored", aHas?.n === 1 && bHas?.n === 0, `a=${aHas?.n} b=${bHas?.n}`);

    // ---------- C12: expired JWT -> 401 ----------
    r = await req("GET", "/api/classroom/subjects", { token: makeExpiredToken(1) });
    check("C12 expired JWT -> 401", r.status === 401, `${r.status}`);

    // ---------- C13: recommendation ----------
    r = await req("GET", "/api/classroom/recommendation", { token: tokenA });
    const recA = r.json?.data;
    check("C13a A recommended: DBMS -> Transactions", recA?.topicId === 9 && recA.subjectName === "DBMS" && recA.topicTitle === "Transactions" && recA.reason.includes("next"), JSON.stringify(recA));
    r = await req("GET", "/api/classroom/recommendation", { token: tokenB });
    const recB = r.json?.data;
    check("C13b B recommended: DSA (weak subject) -> Arrays", recB?.topicId === 21 && recB.subjectName === "DSA" && recB.topicTitle === "Arrays" && recB.reason.includes("weak"), JSON.stringify(recB));
    r = await req("GET", "/api/classroom/recommendation", { token: tokenC });
    const recC = r.json?.data;
    check("C13c C recommended: DBMS -> Introduction (start)", recC?.topicId === 1 && recC.subjectName === "DBMS" && recC.reason.includes("Start"), JSON.stringify(recC));

    // ---------- C14: achievement on first classroom completion (C) ----------
    r = await req("POST", "/api/classroom/topics/1/complete", { token: tokenC });
    check("C14a C completes first topic (10 XP)", r.status === 200 && r.json?.data?.xpEarned === 10, JSON.stringify(r.json?.data));
    r = await req("GET", "/api/dashboard", { token: tokenC });
    const achC = r.json?.data?.achievements || [];
    check("C14b FIRST_CLASSROOM_TOPIC unlocked for C", achC.some((a) => a.title === "First Classroom Topic"), JSON.stringify(achC));
    const uaRow = (await q("SELECT COUNT(*) AS n FROM user_achievements ua JOIN achievements a ON a.id = ua.achievement_id WHERE ua.user_id = 3 AND a.code = 'FIRST_CLASSROOM_TOPIC'"))[0];
    check("C14c achievement row exists", uaRow?.n === 1, `${uaRow?.n}`);

    // ---------- C15: dashboard consistency (A, while completed) ----------
    r = await req("GET", "/api/dashboard", { token: tokenA });
    const dashA = r.json?.data;
    check("C15 dashboard reflects completed topic (18/28 = 64%)", dashA?.learning?.completedTopics === 18 && dashA.learning.overallProgress === 64, JSON.stringify(dashA?.learning));
  } finally {
    await conn.query("DELETE FROM topic_progress WHERE user_id = 1 AND topic_id = 10");
    await conn.query("DELETE FROM xp_transactions WHERE user_id = 1 AND source = 'TOPIC_COMPLETED' AND reference_id = 10");
    await conn.query("DELETE FROM activities WHERE user_id = 1 AND activity_type = 'TOPIC_COMPLETED' AND reference_id = 10");
    await conn.query("DELETE FROM user_achievements WHERE user_id = 1 AND achievement_id = (SELECT id FROM achievements WHERE code = 'FIRST_CLASSROOM_TOPIC')");
    await conn.query("DELETE FROM activities WHERE user_id = 1 AND activity_type = 'ACHIEVEMENT' AND reference_id = (SELECT id FROM achievements WHERE code = 'FIRST_CLASSROOM_TOPIC')");
    await conn.query("DELETE FROM topic_progress WHERE user_id = 3");
    await conn.query("DELETE FROM xp_transactions WHERE user_id = 3");
    await conn.query("DELETE FROM activities WHERE user_id = 3");
    await conn.query("DELETE FROM user_achievements WHERE user_id = 3");
    await conn.end();
  }

  // ---------- C16: state fully restored ----------
  r = await req("GET", "/api/dashboard", { token: tokenA });
  const dashRestored = r.json?.data;
  check("C16a A restored: 17/28 = 61%, xp 1385", dashRestored?.learning?.completedTopics === 17 && dashRestored.learning.overallProgress === 61 && dashRestored.coding.xp === 1385, JSON.stringify(dashRestored?.learning) + " | " + JSON.stringify(dashRestored?.coding));
  r = await req("GET", "/api/classroom/topics/10", { token: tokenA });
  check("C16b topic 10 incomplete again for A", r.json?.data?.completed === false, JSON.stringify(r.json?.data));
  r = await req("GET", "/api/dashboard", { token: tokenC });
  const dashC = r.json?.data;
  check("C16c C clean again (0 achievements, 0 xp, 0 topics)", dashC?.achievements?.length === 0 && dashC.coding.xp === 0 && dashC.learning.completedTopics === 0, JSON.stringify(dashC?.achievements) + " | " + JSON.stringify(dashC?.coding));

  console.log("\n=== Classroom E2E Results ===");
  for (const line of results) console.log(line);
  console.log(`\n${pass} passed, ${fail} failed`);
  process.exit(fail === 0 ? 0 : 1);
};

run().catch((err) => {
  console.error(err);
  process.exit(1);
});
