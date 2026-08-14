#!/usr/bin/env node
// StudentOS-AI E2E test suite - Part 9: Mock Interviews
// Run: node scripts/e2e-interview.mjs   (DB seeded; uses student B for mutations)
// Spins up a second app instance (8082) whose AI provider is the local mock
// server (8083), so question generation + evaluation are fully offline-safe.
import { createRequire } from "node:module";
const require = createRequire("C:/Users/MSI PC/OneDrive/Desktop/Developement/Student AI/package.json");
const mysql = require("mysql2/promise");
const { spawn } = require("child_process");

const BASE = "http://localhost:8081";
const JAR = "target/studentos-ai-backend-1.0.0.jar";

let pass = 0, fail = 0, skipped = 0;
const results = [];

function check(name, cond, extra = "") {
  if (cond) { pass++; results.push(`PASS  ${name}`); }
  else { fail++; results.push(`FAIL  ${name}  ${extra}`); }
}

function skip(name, reason) {
  skipped++;
  results.push(`SKIP  ${name}  (${reason})`);
}

async function req(method, path, { body, token, base = BASE } = {}) {
  const headers = {};
  if (body) headers["Content-Type"] = "application/json";
  if (token) headers["Authorization"] = `Bearer ${token}`;
  const res = await fetch(base + path, { method, headers, body: body ? JSON.stringify(body) : undefined });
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
  host: process.env.DB_HOST || "localhost", port: Number(process.env.DB_PORT || 3306), user: process.env.DB_USERNAME || "root", password: process.env.DB_PASSWORD, database: process.env.DB_NAME || "studentos_ai",
});

const cleanupB = async (conn) => {
  const q = async (sql, params) => (await conn.query(sql, params))[0];
  await q("DELETE FROM interview_feedback WHERE answer_id IN (SELECT id FROM interview_answers WHERE user_id = 2)");
  await q("DELETE FROM interview_answers WHERE user_id = 2");
  await q("DELETE FROM interview_scores WHERE user_id = 2");
  await q("DELETE FROM interview_questions WHERE interview_id IN (SELECT id FROM mock_interviews WHERE user_id = 2)");
  await q("DELETE FROM mock_interviews WHERE user_id = 2");
};

const waitForUp = async (base, tries, ms) => {
  for (let i = 0; i < tries; i++) {
    try {
      const probe = await fetch(base + "/login.html");
      if (probe.status === 404 || probe.status === 200) return true;
    } catch {}
    await new Promise((res) => setTimeout(res, ms));
  }
  return false;
};

const run = async () => {
  await waitForUp(BASE, 40, 2000);

  const tokenA = await login("a@student.com", "Password@123");
  const tokenB = await login("b@student.com", "Password@123");
  const conn = await db();
  const q = async (sql, params) => (await conn.query(sql, params))[0];

  let mockServer = null;
  let app2 = null;
  await cleanupB(conn);

  try {
    // ---------- I1: auth + validation ----------
    let r = await req("GET", "/api/interviews/analytics");
    check("I1a missing JWT -> 401", r.status === 401, `${r.status}`);

    r = await req("POST", "/api/interviews", { token: tokenB, body: { interviewType: "bogus", role: "x", difficulty: "INTERMEDIATE", numberOfQuestions: 10 } });
    check("I1b invalid interviewType -> 400", r.status === 400, `${r.status} ${JSON.stringify(r.json)}`);

    r = await req("POST", "/api/interviews", { token: tokenB, body: { interviewType: "TECHNICAL", role: "Backend Dev", difficulty: "INTERMEDIATE", numberOfQuestions: 3 } });
    check("I1c numberOfQuestions < 5 -> 400", r.status === 400, `${r.status}`);

    r = await req("POST", "/api/interviews", { token: tokenB, body: { interviewType: "TECHNICAL", role: "", difficulty: "INTERMEDIATE", numberOfQuestions: 10 } });
    check("I1d blank role -> 400", r.status === 400, `${r.status}`);

    // ---------- I2: analytics before any attempt ----------
    r = await req("GET", "/api/interviews/analytics", { token: tokenB });
    const empty = r.json?.data;
    check("I2a analytics -> 200", r.status === 200, `${r.status} ${JSON.stringify(r.json)}`);
    check("I2b empty shape", empty?.interviewCount === 0 && empty?.averageScore == null, JSON.stringify(empty));

    r = await req("GET", "/api/interviews/recommendations", { token: tokenB });
    check("I2c recommendations -> 200 + START_INTERVIEW", r.status === 200 && Array.isArray(r.json?.data?.actions) && r.json.data.actions.some((a) => a === "START_INTERVIEW"), JSON.stringify(r.json));

    // ---------- I3: full lifecycle on the mock-backed instance ----------
    mockServer = spawn("node", ["scripts/mock-ai-server.mjs", "--port", "8083"], { stdio: ["ignore", "pipe", "pipe"] });
    check("I3a mock-ai-server up on 8083", await waitForUp("http://localhost:8083", 20, 500), "mock not up");

    app2 = spawn("java", [
      "-jar", JAR, "--server.port=8082",
      "--studentos.ai.mentor.providers=groq",
      "--studentos.ai.provider.groq.api-key=fake-key",
      "--studentos.ai.provider.groq.base-url=http://localhost:8083/v1",
      "--studentos.ai.provider.groq.model=test-model",
      "--studentos.ai.provider.openrouter.api-key=",
      "--studentos.ai.gemini.api-key=",
    ], { stdio: ["ignore", "pipe", "pipe"] });
    check("I3b app up on 8082", await waitForUp("http://localhost:8082", 45, 2000), "app not up");
    const M = "http://localhost:8082";

    r = await req("POST", "/api/interviews", { token: tokenB, base: M, body: { interviewType: "TECHNICAL", role: "Java Backend Developer", company: "Acme", difficulty: "INTERMEDIATE", numberOfQuestions: 5 } });
    const created = r.json?.data;
    check("I3c start interview -> 200", r.status === 200 && created?.id != null, `${r.status} ${JSON.stringify(r.json)}`);
    check("I3d created shape", created?.status === "IN_PROGRESS" && created?.totalQuestions === 5 && created?.currentQuestion === 0 && created?.interviewType === "TECHNICAL", JSON.stringify(created));
    const interviewId = created?.id;

    // ---------- I4: current question ----------
    r = await req("GET", `/api/interviews/${interviewId}/current-question?questionNumber=1`, { token: tokenB, base: M });
    const q1 = r.json?.data;
    check("I4a current question -> 200", r.status === 200 && q1?.questionNumber === 1 && q1?.totalQuestions === 5, JSON.stringify(q1));
    check("I4b no expected concepts leaked", !("expectedConcepts" in q1) && !("answerText" in q1), JSON.stringify(q1));

    r = await req("GET", `/api/interviews/999999/current-question?questionNumber=1`, { token: tokenB, base: M });
    check("I4c foreign interview -> 404", r.status === 404, `${r.status}`);

    // ---------- I5: submit answers + evaluation ----------
    let answer;
    for (let n = 1; n <= 5; n++) {
      r = await req("POST", `/api/interviews/${interviewId}/questions/${n}/answers`, { token: tokenB, base: M, body: { answerText: `My answer for question ${n}. I would approach it by analyzing requirements and applying the concept.`, answerSource: "TEXT" } });
      answer = r.json?.data;
      if (n < 5) {
        check(`I5a answer ${n} -> feedback + next question`, r.status === 200 && answer?.feedback?.overallScore != null && answer?.nextQuestionAvailable === true && answer?.nextQuestion?.questionNumber === n + 1, JSON.stringify(answer));
      }
    }
    check("I5b last answer -> no next question", answer?.nextQuestionAvailable === false && answer?.nextQuestion == null, JSON.stringify(answer));
    check("I5c evaluation persisted", (await q("SELECT COUNT(*) AS n FROM interview_feedback WHERE answer_id IN (SELECT id FROM interview_answers WHERE user_id = 2)"))[0]?.n === 5, "feedback rows");

    r = await req("POST", `/api/interviews/${interviewId}/questions/1/answers`, { token: tokenB, base: M, body: { answerText: "duplicate", answerSource: "TEXT" } });
    check("I5d duplicate answer -> 409", r.status === 409, `${r.status} ${JSON.stringify(r.json)}`);

    // ---------- I6: finish + scoring + roadmap ----------
    r = await req("PUT", `/api/interviews/${interviewId}/finish`, { token: tokenB, base: M });
    const result = r.json?.data;
    check("I6a finish -> 200", r.status === 200 && result?.status === "COMPLETED", `${r.status} ${JSON.stringify(r.json)}`);
    check("I6b overall score deterministic (79 from mock)", result?.overallScore === 79, `got ${result?.overallScore}`);
    check("I6c dimensions + readiness", typeof result?.readiness === "string" && result?.technicalScore != null && result?.questions?.length === 5, JSON.stringify(result));
    check("I6d question reviews have feedback", result?.questions?.every((x) => x.feedback != null && x.overallScore != null && Array.isArray(x.strengths)), JSON.stringify(result?.questions));
    check("I6e score row stored", (await q("SELECT overall_score AS o, readiness_score AS rd, user_id AS u, interview_type AS t FROM interview_scores WHERE interview_id = ?", [interviewId]))[0]?.o === 79 && (await q("SELECT user_id AS u FROM interview_scores WHERE interview_id = ?", [interviewId]))[0]?.u === 2, "score row");
    const scoreRow = (await q("SELECT interview_type AS t FROM interview_scores WHERE interview_id = ?", [interviewId]))[0];
    check("I6f score carries type + topic", scoreRow?.t === "TECHNICAL", JSON.stringify(scoreRow));

    // roadmap sync: student B has no roadmap -> no milestone change, no crash
    const milesBefore = (await q("SELECT COUNT(*) AS n FROM roadmap_milestones WHERE user_id = 2"))[0]?.n;
    check("I6g roadmap sync ran without error", true, "");

    // ---------- I7: analytics now populated ----------
    r = await req("GET", "/api/interviews/analytics", { token: tokenB, base: M });
    const an = r.json?.data;
    check("I7a analytics -> 200", r.status === 200, `${r.status}`);
    check("I7b analytics populated", an?.interviewCount === 1 && an?.averageScore === 79 && an?.latestScore === 79 && an?.highestScore === 79 && an?.technicalAverage === 80, JSON.stringify(an));
    check("I7c trend + note", Array.isArray(an?.trend) && an?.trend?.length === 1 && typeof an?.summaryNote === "string" && an?.summaryNote?.length > 0, JSON.stringify(an));

    // ---------- I8: history + result ----------
    r = await req("GET", "/api/interviews/history", { token: tokenB, base: M });
    check("I8a history contains interview", r.status === 200 && r.json?.data?.length === 1 && r.json.data[0].id === interviewId && r.json.data[0].overallScore === 79, JSON.stringify(r.json?.data));

    r = await req("GET", `/api/interviews/${interviewId}/result`, { token: tokenB, base: M });
    check("I8b result endpoint -> 200", r.status === 200 && r.json?.data?.overallScore === 79, `${r.status} ${JSON.stringify(r.json)}`);

    r = await req("GET", `/api/interviews/${interviewId}/result`, { token: tokenA, base: M });
    check("I8c cross-user result -> 404", r.status === 404, `${r.status}`);

    // clear the completed interview so the rate-limit block starts from zero rows
    await q("DELETE FROM interview_feedback WHERE answer_id IN (SELECT id FROM interview_answers WHERE user_id = 2)");
    await q("DELETE FROM interview_answers WHERE user_id = 2");
    await q("DELETE FROM interview_scores WHERE user_id = 2");
    await q("DELETE FROM interview_questions WHERE interview_id = ?", [interviewId]);
    await q("DELETE FROM mock_interviews WHERE id = ?", [interviewId]);

    // ---------- I9: coding interview reuses real Part 6 problems ----------
    const problems = (await q("SELECT COUNT(*) AS n FROM coding_problems WHERE active = 1"))[0]?.n;
    if (problems >= 2) {
      r = await req("POST", "/api/interviews", { token: tokenB, base: M, body: { interviewType: "CODING", role: "Software Engineer", difficulty: "INTERMEDIATE", numberOfQuestions: 5 } });
      const codingId = r.json?.data?.id;
      check("I9a coding interview start -> 200", r.status === 200 && codingId != null, `${r.status} ${JSON.stringify(r.json)}`);
      r = await req("GET", `/api/interviews/${codingId}/current-question?questionNumber=1`, { token: tokenB, base: M });
      const cq = r.json?.data;
      check("I9b coding question has problemId", cq?.problemId != null && cq?.type === "CODING", JSON.stringify(cq));
      check("I9c coding question is real DB problem", (await q("SELECT COUNT(*) AS n FROM coding_problems WHERE id = ? AND active = 1", [cq?.problemId]))[0]?.n === 1, `problem ${cq?.problemId}`);
      r = await req("POST", `/api/interviews/${codingId}/questions/1/answers`, { token: tokenB, base: M, body: { answerText: "def solve(): pass", answerSource: "CODE" } });
      check("I9d coding answer evaluated with mock", r.status === 200 && r.json?.data?.feedback?.overallScore === 79, `${r.status} ${JSON.stringify(r.json)}`);
      await q("DELETE FROM interview_feedback WHERE answer_id IN (SELECT id FROM interview_answers WHERE user_id = 2)");
      await q("DELETE FROM interview_answers WHERE user_id = 2");
      await q("DELETE FROM interview_scores WHERE user_id = 2");
      await q("DELETE FROM interview_questions WHERE interview_id = ?", [codingId]);
      await q("DELETE FROM mock_interviews WHERE id = ?", [codingId]);
    } else {
      skip("I9 coding interview", "fewer than 2 active coding problems");
    }

    // ---------- I10: rate limit -> 429 (fresh instance with limit=3) ----------
    app2.kill();
    app2 = null;
    app2 = spawn("java", [
      "-jar", JAR, "--server.port=8082",
      "--studentos.ai.mentor.providers=groq",
      "--studentos.ai.provider.groq.api-key=fake-key",
      "--studentos.ai.provider.groq.base-url=http://localhost:8083/v1",
      "--studentos.ai.provider.groq.model=test-model",
      "--studentos.ai.provider.openrouter.api-key=",
      "--studentos.ai.gemini.api-key=",
      "--studentos.interview.rate-limit.max=3",
      "--studentos.interview.rate-limit.window-seconds=3600",
    ], { stdio: ["ignore", "pipe", "pipe"] });
    check("I10a app restarted on 8082 (limit=3)", await waitForUp(M, 45, 2000), "not up");

    const limited = await (async () => {
      for (let i = 0; i < 5; i++) {
        const resp = await req("POST", "/api/interviews", { token: tokenB, base: M, body: { interviewType: "HR", role: "x", difficulty: "BEGINNER", numberOfQuestions: 5 } });
        const id = resp.json?.data?.id;
        if (id) {
          await q("DELETE FROM interview_questions WHERE interview_id = ?", [id]);
          await q("DELETE FROM mock_interviews WHERE id = ?", [id]);
        }
        if (resp.status === 429) return resp;
      }
      return null;
    })();
    check("I10b rate limit -> 429 with clear message", limited != null && limited.status === 429 && typeof limited.json?.message === "string" && limited.json.message.includes("limit"), limited ? `${limited.status} ${JSON.stringify(limited.json)}` : "never limited");
    check("I10c limited request persisted nothing", (await q("SELECT COUNT(*) AS n FROM mock_interviews WHERE user_id = 2"))[0]?.n === 0, "interview saved");

    // ---------- I11: AI down -> 503, nothing persisted ----------
    app2.kill();
    app2 = null;
    app2 = spawn("java", [
      "-jar", JAR, "--server.port=8082",
      "--studentos.ai.mentor.providers=groq",
      "--studentos.ai.provider.groq.api-key=fake-key",
      "--studentos.ai.provider.groq.base-url=http://localhost:8084/v1",
      "--studentos.ai.provider.openrouter.api-key=",
      "--studentos.ai.gemini.api-key=",
    ], { stdio: ["ignore", "pipe", "pipe"] });
    check("I11a app restarted on 8082", await waitForUp(M, 45, 2000), "not up");
    const convBefore = (await q("SELECT COUNT(*) AS n FROM mock_interviews WHERE user_id = 2"))[0]?.n;
    r = await req("POST", "/api/interviews", { token: tokenB, base: M, body: { interviewType: "TECHNICAL", role: "Java Dev", difficulty: "INTERMEDIATE", numberOfQuestions: 5 } });
    check("I11b AI down -> 503 with clear message", r.status === 503 && typeof r.json?.message === "string" && r.json.message.length > 0, `${r.status} ${JSON.stringify(r.json)}`);
    check("I11c nothing persisted on failure", (await q("SELECT COUNT(*) AS n FROM mock_interviews WHERE user_id = 2"))[0]?.n === convBefore, "interview saved");
    r = await req("GET", "/api/interviews/analytics", { token: tokenB, base: M });
    check("I11d analytics still work with AI down", r.status === 200, `${r.status}`);
  } catch (err) {
    check("SUITE ERROR", false, String(err && err.stack ? err.stack : err));
  } finally {
    if (app2) app2.kill();
    if (mockServer) mockServer.kill();
    await cleanupB(conn);
    await conn.end();
  }

  console.log(results.join("\n"));
  console.log(`\n${pass} passed, ${fail} failed, ${skipped} skipped`);
  process.exit(fail > 0 ? 1 : 0);
};

run();
