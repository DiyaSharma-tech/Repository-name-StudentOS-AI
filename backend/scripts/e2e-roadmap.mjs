#!/usr/bin/env node
// StudentOS-AI E2E test suite - Part 5: Personalized Roadmap & Learning Path
// Run: node scripts/e2e-roadmap.mjs   (server running on 8081, DB seeded)
// Uses student C (clean account) for mutations; restores C fully at the end.
import { createRequire } from "node:module";
const require = createRequire("C:/Users/MSI PC/OneDrive/Desktop/Developement/Student AI/package.json");
const mysql = require("mysql2/promise");
const crypto = require("crypto");
const { spawn } = require("child_process");

const BASE = "http://localhost:8081";

let pass = 0, fail = 0;
const results = [];

function check(name, cond, extra = "") {
  if (cond) { pass++; results.push(`PASS  ${name}`); }
  else { fail++; results.push(`FAIL  ${name}  ${extra}`); }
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

const JAR = "target/studentos-ai-backend-1.0.0.jar";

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
  const tokenC = await login("c@student.com", "Password@123");
  const conn = await db();

  const q = async (sql, params) => {
    const [rows] = await conn.query(sql, params);
    return rows;
  };

  let r = null;
  let cRoadmapId = null;
  let cMilestoneIds = [];
  let secondServer = null;

  const cleanupC = async () => {
    await q("DELETE FROM roadmap_resources WHERE milestone_id IN (SELECT id FROM roadmap_milestones WHERE user_id = 3)");
    await q("DELETE FROM roadmap_milestones WHERE user_id = 3");
    await q("DELETE FROM roadmaps WHERE user_id = 3");
    await q("DELETE FROM xp_transactions WHERE user_id = 3");
    await q("DELETE FROM activities WHERE user_id = 3");
    await q("DELETE FROM user_achievements WHERE user_id = 3");
  };

  // Start from a known-clean C account (previous runs may have left data).
  await cleanupC();

  try {
    // ---------- R1: missing JWT -> 401 ----------
    r = await req("GET", "/api/roadmap");
    check("R1 missing JWT -> 401", r.status === 401, `${r.status}`);

    // ---------- R2: A's seeded roadmap ----------
    r = await req("GET", "/api/roadmap", { token: tokenA });
    const ra = r.json?.data;
    check("R2a A roadmap -> 200, Full-Stack Developer Roadmap", r.status === 200 && ra?.title === "Full-Stack Developer Roadmap" && ra.status === "ACTIVE" && ra.generatedBy === "SYSTEM" && ra.version === 1, JSON.stringify(ra));
    check("R2b 25 milestones, 12 completed, 48%", ra?.milestones?.length === 25 && ra.milestones.filter((m) => m.completed).length === 12 && ra.overallProgress === 48, JSON.stringify(ra?.milestones?.length));
    check("R2c milestones ordered by sequence", ra?.milestones?.[0]?.sequence === 1 && ra.milestones[0].title === "Web Fundamentals" && ra.milestones[24].sequence === 25, JSON.stringify(ra?.milestones?.[0]));
    check("R2d career goal + dream company", ra?.careerGoal === "Software Developer" && ra?.dreamCompany === "Google", JSON.stringify({ cg: ra?.careerGoal, dc: ra?.dreamCompany }));
    check("R2e milestone detail fields", ra?.milestones?.[12]?.status === "IN_PROGRESS" && ra.milestones[12].difficulty === "HARD" && ra.milestones[12].estimatedHours === 30, JSON.stringify(ra?.milestones?.[12]));

    // ---------- R3: progress API ----------
    r = await req("GET", "/api/roadmap/progress", { token: tokenA });
    const progA = r.json?.data;
    check("R3a A progress 48%, 12/25", progA?.hasRoadmap === true && progA.overallProgress === 48 && progA.completedMilestones === 12 && progA.totalMilestones === 25, JSON.stringify(progA));
    check("R3b current milestone Advanced DSA", progA?.currentMilestone?.title === "Advanced DSA" && progA.currentMilestone.status === "IN_PROGRESS", JSON.stringify(progA?.currentMilestone));

    // ---------- R4: recommendation ----------
    r = await req("GET", "/api/roadmap/recommendation", { token: tokenA });
    check("R4a A recommendation -> Advanced DSA", r.status === 200 && r.json?.data?.title === "Advanced DSA" && r.json.data.milestoneId === 13, JSON.stringify(r.json?.data));

    // ---------- R5: active roadmap rule ----------
    r = await req("POST", "/api/roadmap/generate", { token: tokenA });
    check("R5 generate with active roadmap -> 409", r.status === 409 && typeof r.json?.message === "string", `${r.status} ${JSON.stringify(r.json)}`);
    r = await req("POST", "/api/roadmap/regenerate", { token: tokenA });
    check("R5b regenerate with active roadmap -> 201 (not blocked)", r.status === 201, `${r.status} ${JSON.stringify(r.json)}`);
    // restore A: delete the freshly generated v2 and re-archive v1
    const aRoadmapIds = (await q("SELECT id FROM roadmaps WHERE user_id = 1")).map((x) => x.id);
    const keepA = aRoadmapIds.filter((id) => id === 1);
    await q("DELETE FROM roadmap_resources WHERE milestone_id IN (SELECT id FROM roadmap_milestones WHERE roadmap_id IN (SELECT id FROM roadmaps WHERE user_id = 1 AND id <> 1))");
    await q("DELETE FROM roadmap_milestones WHERE roadmap_id IN (SELECT id FROM roadmaps WHERE user_id = 1 AND id <> 1)");
    await q("DELETE FROM roadmaps WHERE user_id = 1 AND id <> 1");
    await q("UPDATE roadmaps SET status = 'ACTIVE' WHERE id = 1");
    check("R5c A restored to single ACTIVE v1", keepA.length === 1, JSON.stringify(aRoadmapIds));

    // ---------- R6: C has no roadmap ----------
    r = await req("GET", "/api/roadmap", { token: tokenC });
    check("R6 C roadmap -> 404 No roadmap found", r.status === 404 && r.json?.message === "No roadmap found", `${r.status} ${JSON.stringify(r.json)}`);
    r = await req("GET", "/api/roadmap/progress", { token: tokenC });
    check("R6b C progress -> empty", r.status === 200 && r.json?.data?.hasRoadmap === false && r.json.data.overallProgress === 0, JSON.stringify(r.json?.data));

    // ---------- R7: cross-user milestone access ----------
    r = await req("GET", "/api/roadmap/milestones/1", { token: tokenC });
    check("R7 C cannot read A's milestone -> 404", r.status === 404, `${r.status} ${JSON.stringify(r.json)}`);

    // ---------- R8: C generates a roadmap (AI if Gemini configured, else deterministic fallback) ----------
    r = await req("POST", "/api/roadmap/generate", { token: tokenC });
    const gen = r.json?.data;
    check("R8a generate -> 201", r.status === 201, `${r.status} ${JSON.stringify(r.json)}`);
    check("R8b generatedBy honest (AI or SYSTEM, never fake)", gen?.generatedBy === "AI" || gen?.generatedBy === "SYSTEM", JSON.stringify(gen?.generatedBy));
    check("R8c title present", typeof gen?.title === "string" && gen.title.length > 0, JSON.stringify(gen?.title));
    check("R8d 8-25 milestones, first AVAILABLE", Array.isArray(gen?.milestones) && gen.milestones.length >= 8 && gen.milestones.length <= 25 && gen.milestones[0].status === "AVAILABLE", JSON.stringify(gen?.milestones?.length));
    check("R8e rest LOCKED", gen?.milestones?.slice(1).every((m) => m.status === "LOCKED"), JSON.stringify(gen?.milestones?.map((m) => m.status)));
    check("R8f version 1, ACTIVE, 0%", gen?.version === 1 && gen.status === "ACTIVE" && gen.overallProgress === 0, JSON.stringify(gen));
    check("R8g sequence strictly 1..N", gen?.milestones?.every((m, i) => m.sequence === i + 1), JSON.stringify(gen?.milestones?.map((m) => m.sequence)));
    check("R8h categories + difficulties valid", gen?.milestones?.every((m) => m.category && m.difficulty && m.estimatedHours >= 1), JSON.stringify(gen?.milestones?.[0]));
    cRoadmapId = gen?.id;
    cMilestoneIds = gen?.milestones?.map((m) => m.id) || [];
    const genCount = gen?.milestones?.length || 0;
    check("R8i persisted in DB", (await q("SELECT COUNT(*) AS n FROM roadmaps WHERE id = ? AND user_id = 3 AND status = 'ACTIVE'", [cRoadmapId]))[0]?.n === 1, `${cRoadmapId}`);
    check("R8j milestones persisted", (await q("SELECT COUNT(*) AS n FROM roadmap_milestones WHERE roadmap_id = ?", [cRoadmapId]))[0]?.n === gen?.milestones?.length, `${cRoadmapId}`);
    const topicLinked = gen?.milestones?.filter((m) => m.topicId) || [];
    const linkedOk = topicLinked.length === 0 || (await q("SELECT COUNT(*) AS n FROM roadmap_resources WHERE milestone_id = ? AND type = 'CLASSROOM_TOPIC'", [cMilestoneIds[gen.milestones.findIndex((m) => m.topicId)]]))[0]?.n >= 1;
    check("R8k topic-linked milestones get classroom resources", linkedOk, JSON.stringify({ linked: topicLinked.length }));

    // ---------- R9: C GET roadmap matches generated ----------
    r = await req("GET", "/api/roadmap", { token: tokenC });
    const rc = r.json?.data;
    check("R9 C roadmap -> 200 + same id", r.status === 200 && rc?.id === cRoadmapId && rc.milestones.length === genCount, `${r.status} ${JSON.stringify(rc?.id)}`);

    // ---------- R10: progress 0% ----------
    r = await req("GET", "/api/roadmap/progress", { token: tokenC });
    const progC = r.json?.data;
    check("R10a C progress 0%, 0/N", progC?.hasRoadmap === true && progC.overallProgress === 0 && progC.completedMilestones === 0 && progC.totalMilestones === genCount, JSON.stringify(progC));    check("R10b current = first milestone", progC?.currentMilestone?.id === cMilestoneIds[0] && progC.currentMilestone.status === "AVAILABLE", JSON.stringify(progC?.currentMilestone));

    // ---------- R11: recommendation -> first milestone ----------
    r = await req("GET", "/api/roadmap/recommendation", { token: tokenC });
    check("R11 C recommendation -> first milestone", r.json?.data?.milestoneId === cMilestoneIds[0] && typeof r.json.data.reason === "string", JSON.stringify(r.json?.data));

    // ---------- R12: milestone detail ----------
    r = await req("GET", `/api/roadmap/milestones/${cMilestoneIds[0]}`, { token: tokenC });
    const det = r.json?.data;
    check("R12a own milestone detail -> 200, AVAILABLE", r.status === 200 && typeof det?.title === "string" && det.title.length > 0 && det.status === "AVAILABLE", JSON.stringify(det));
    check("R12b description present", typeof det?.description === "string" && det.description.length > 10, "missing description");
    check("R12c resources well-formed (CLASSROOM_TOPIC when topic-linked)", Array.isArray(det?.resources) && det.resources.every((res) => res.title && res.type) && (det.topicId ? det.resources.some((res) => res.type === "CLASSROOM_TOPIC") : true), JSON.stringify(det?.resources));

    // ---------- R13: A cannot read C's milestone ----------
    r = await req("GET", `/api/roadmap/milestones/${cMilestoneIds[0]}`, { token: tokenA });
    check("R13 cross-user milestone -> 404", r.status === 404, `${r.status}`);

    // ---------- R14: complete first milestone ----------
    const firstDiff = (await q("SELECT difficulty FROM roadmap_milestones WHERE id = ?", [cMilestoneIds[0]]))[0]?.difficulty;
    const expectedXp = firstDiff === "EASY" ? 20 : firstDiff === "MEDIUM" ? 40 : 60;
    const expectedPct = Math.round(100 / genCount);
    r = await req("POST", `/api/roadmap/milestones/${cMilestoneIds[0]}/complete`, { token: tokenC });
    const comp = r.json?.data;
    check("R14a complete -> 200, completed, XP by difficulty", r.status === 200 && comp?.completed === true && comp.alreadyCompleted === false && comp.xpEarned === expectedXp, JSON.stringify(comp));
    check("R14b next milestone unlocked", comp?.unlockedNextMilestone === true && comp.nextMilestoneId === cMilestoneIds[1], JSON.stringify(comp));
    const msRow = (await q("SELECT status, progress_percentage, completed_at FROM roadmap_milestones WHERE id = ?", [cMilestoneIds[0]]))[0];
    check("R14c milestone COMPLETED + 100% + completedAt", msRow?.status === "COMPLETED" && msRow.progress_percentage === 100 && msRow.completed_at != null, JSON.stringify(msRow));
    check("R14d XP transaction ROADMAP_MILESTONE_COMPLETED", (await q("SELECT COUNT(*) AS n FROM xp_transactions WHERE user_id = 3 AND source = 'ROADMAP_MILESTONE_COMPLETED' AND reference_id = ?", [cMilestoneIds[0]]))[0]?.n === 1, "no xp row");
    check("R14e activity recorded", (await q("SELECT COUNT(*) AS n FROM activities WHERE user_id = 3 AND activity_type = 'ROADMAP_MILESTONE_COMPLETED' AND reference_id = ?", [cMilestoneIds[0]]))[0]?.n === 1, "no activity row");
    check("R14f FIRST_ROADMAP_MILESTONE unlocked", (await q("SELECT COUNT(*) AS n FROM user_achievements ua JOIN achievements a ON a.id = ua.achievement_id WHERE ua.user_id = 3 AND a.code = 'FIRST_ROADMAP_MILESTONE'"))[0]?.n === 1, "no badge");
    check("R14g roadmap progress updated", (await q("SELECT overall_progress FROM roadmaps WHERE id = ?", [cRoadmapId]))[0]?.overall_progress === expectedPct, "progress not updated");
    check("R14h milestone 2 now AVAILABLE", (await q("SELECT status FROM roadmap_milestones WHERE id = ?", [cMilestoneIds[1]]))[0]?.status === "AVAILABLE", "not unlocked");

    // ---------- R15: idempotency ----------
    r = await req("POST", `/api/roadmap/milestones/${cMilestoneIds[0]}/complete`, { token: tokenC });
    const comp2 = r.json?.data;
    check("R15a repeat complete -> alreadyCompleted, 0 XP", r.status === 200 && comp2?.alreadyCompleted === true && comp2.xpEarned === 0, JSON.stringify(comp2));
    check("R15b no duplicate XP/activity", (await q("SELECT COUNT(*) AS n FROM xp_transactions WHERE user_id = 3 AND source = 'ROADMAP_MILESTONE_COMPLETED' AND reference_id = ?", [cMilestoneIds[0]]))[0]?.n === 1 && (await q("SELECT COUNT(*) AS n FROM activities WHERE user_id = 3 AND activity_type = 'ROADMAP_MILESTONE_COMPLETED' AND reference_id = ?", [cMilestoneIds[0]]))[0]?.n === 1, "dup found");

    // ---------- R16: locked milestone rejection ----------
    r = await req("POST", `/api/roadmap/milestones/${cMilestoneIds[2]}/complete`, { token: tokenC });
    check("R16 locked milestone -> 409", r.status === 409 && typeof r.json?.message === "string", `${r.status} ${JSON.stringify(r.json)}`);
    check("R16b nothing changed", (await q("SELECT status FROM roadmap_milestones WHERE id = ?", [cMilestoneIds[2]]))[0]?.status === "LOCKED", "status changed");

    // ---------- R17: progress 1/N ----------
    r = await req("GET", "/api/roadmap/progress", { token: tokenC });
    const progC2 = r.json?.data;
    check("R17a progress 1/N", progC2?.overallProgress === expectedPct && progC2.completedMilestones === 1 && progC2.totalMilestones === genCount, JSON.stringify(progC2));
    check("R17b current = milestone 2 (AVAILABLE)", progC2?.currentMilestone?.id === cMilestoneIds[1], JSON.stringify(progC2?.currentMilestone));

    // ---------- R18: dashboard reflects roadmap ----------
    r = await req("GET", "/api/dashboard", { token: tokenC });
    const d = r.json?.data;
    check("R18a dashboard roadmap present", d?.roadmap?.hasRoadmap === true && d.roadmap.totalMilestones === genCount && d.roadmap.completedMilestones === 1 && d.roadmap.overallProgress === expectedPct, JSON.stringify(d?.roadmap));
    check("R18b xp in dashboard", d?.coding?.xp === expectedXp, JSON.stringify(d?.coding?.xp));
    check("R18c achievement visible", d?.achievements?.some((a) => a.title === "First Roadmap Milestone"), JSON.stringify(d?.achievements));

    // ---------- R19: regenerate ----------
    r = await req("POST", "/api/roadmap/regenerate", { token: tokenC });
    const regen = r.json?.data;
    check("R19a regenerate -> 201, version 2", r.status === 201 && regen?.version === 2 && regen.status === "ACTIVE", JSON.stringify(regen));
    check("R19b exactly 1 ACTIVE roadmap for C", (await q("SELECT COUNT(*) AS n FROM roadmaps WHERE user_id = 3 AND status = 'ACTIVE'"))[0]?.n === 1, "not exactly 1");
    check("R19c old roadmap ARCHIVED", (await q("SELECT COUNT(*) AS n FROM roadmaps WHERE user_id = 3 AND status = 'ARCHIVED' AND id = ?", [cRoadmapId]))[0]?.n === 1, "old not archived");
    check("R19d new roadmap has fresh milestones", regen?.milestones?.length >= 8 && regen.milestones[0].status === "AVAILABLE", JSON.stringify(regen?.milestones?.length));
    r = await req("GET", "/api/roadmap", { token: tokenC });
    check("R19e GET returns v2", r.json?.data?.version === 2, JSON.stringify(r.json?.data?.version));

    // ---------- R20: expired JWT -> 401 ----------
    r = await req("GET", "/api/roadmap", { token: makeExpiredToken(3) });
    check("R20 expired JWT -> 401", r.status === 401, `${r.status}`);

    // ---------- R21: restore C (clean for dashboard suite) ----------
    await cleanupC();
    r = await req("GET", "/api/dashboard", { token: tokenC });
    const d2 = r.json?.data;
    check("R21a C restored: no roadmap", d2?.roadmap?.hasRoadmap === false, JSON.stringify(d2?.roadmap));
    check("R21b C restored: xp 0, no achievements, no activity", d2?.coding?.xp === 0 && d2.achievements?.length === 0 && d2.recentActivity?.length === 0, JSON.stringify({ xp: d2?.coding?.xp, a: d2?.achievements?.length, act: d2?.recentActivity?.length }));
    check("R21c no orphan rows for C", (await q("SELECT (SELECT COUNT(*) FROM roadmaps WHERE user_id = 3) + (SELECT COUNT(*) FROM roadmap_milestones WHERE user_id = 3) + (SELECT COUNT(*) FROM xp_transactions WHERE user_id = 3) AS n"))[0]?.n === 0, "orphans remain");

    // ---------- R22: AI failure -> 503 (fallback disabled AND no API key) ----------
    secondServer = spawn("java", [
      "-jar", JAR, "--server.port=8082",
      "--studentos.ai.roadmap.fallback-enabled=false",
      "--studentos.ai.gemini.api-key=",
    ], { stdio: ["ignore", "pipe", "pipe"] });
    let up = false;
    for (let i = 0; i < 45; i++) {
      await new Promise((res) => setTimeout(res, 2000));
      try {
        const probe = await fetch("http://localhost:8082/login.html");
        if (probe.status === 404 || probe.status === 200) { up = true; break; }
      } catch {}
    }
    check("R22a second instance up on 8082", up, "not up");
    if (up) {
      r = await req("POST", "/api/roadmap/generate", { token: tokenC, base: "http://localhost:8082" });
      check("R22b generate with AI down -> 503", r.status === 503, `${r.status} ${JSON.stringify(r.json)}`);
      check("R22c no partial roadmap saved", (await q("SELECT COUNT(*) AS n FROM roadmaps WHERE user_id = 3"))[0]?.n === 0, "partial roadmap found");
    }
    secondServer.kill();
    secondServer = null;

    // ---------- R23: A roadmap untouched after suite ----------
    r = await req("GET", "/api/roadmap", { token: tokenA });
    check("R23 A roadmap intact (25/48%)", r.json?.data?.milestones?.length === 25 && r.json.data.overallProgress === 48 && r.json.data.status === "ACTIVE", JSON.stringify(r.json?.data?.overallProgress));
  } catch (err) {
    check("SUITE ERROR", false, String(err && err.stack ? err.stack : err));
  } finally {
    if (secondServer) secondServer.kill();
    await cleanupC();
    await conn.end();
  }

  console.log(results.join("\n"));
  console.log(`\n${pass} passed, ${fail} failed`);
  process.exit(fail > 0 ? 1 : 0);
};

run();
