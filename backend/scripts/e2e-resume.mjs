#!/usr/bin/env node
// StudentOS-AI E2E test suite - Part 7: Resume Builder, Analyzer & ATS Scoring
// Run: node scripts/e2e-resume.mjs   (server running on 8081, DB seeded)
// Uses student C (clean account) for mutations; restores C fully at the end.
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

async function req(method, path, { body, token, base = BASE } = {}) {
  const headers = {};
  if (body !== undefined) headers["Content-Type"] = "application/json";
  if (token) headers["Authorization"] = `Bearer ${token}`;
  const res = await fetch(base + path, {
    method,
    headers,
    body: body !== undefined ? (typeof body === "string" ? body : JSON.stringify(body)) : undefined,
  });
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

// Minimal but valid PDF (single page, one text run) with correct xref offsets.
function makePdf(text) {
  const stream = `BT /F1 12 Tf 72 720 Td (${text}) Tj ET`;
  const objs = [
    "<< /Type /Catalog /Pages 2 0 R >>",
    "<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
    "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >>",
    `<< /Length ${Buffer.byteLength(stream, "latin1")} >>\nstream\n${stream}\nendstream`,
    "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>",
  ];
  let out = "%PDF-1.4\n";
  const offsets = [];
  objs.forEach((o, i) => {
    offsets.push(Buffer.byteLength(out, "latin1"));
    out += `${i + 1} 0 obj\n${o}\nendobj\n`;
  });
  const xrefPos = Buffer.byteLength(out, "latin1");
  out += `xref\n0 ${objs.length + 1}\n0000000000 65535 f \n`;
  offsets.forEach((off) => { out += String(off).padStart(10, "0") + " 00000 n \n"; });
  out += `trailer\n<< /Size ${objs.length + 1} /Root 1 0 R >>\nstartxref\n${xrefPos}\n%%EOF`;
  return Buffer.from(out, "latin1");
}

async function upload(token, filename, contentType, bytes) {
  const form = new FormData();
  const blob = new Blob([bytes], { type: contentType });
  form.append("file", blob, filename);
  const res = await fetch(`${BASE}/api/resume/upload`, {
    method: "POST",
    headers: { Authorization: `Bearer ${token}` },
    body: form,
  });
  let json = null;
  try { json = await res.json(); } catch {}
  return { status: res.status, json };
}

const ATS_WEIGHTS = { keywordMatch: 25, skillsMatch: 20, experience: 15, projects: 15, education: 10, formatting: 10, contactInformation: 5 };

function recomputeAts(breakdown) {
  let sum = 0;
  for (const [key, weight] of Object.entries(ATS_WEIGHTS)) {
    sum += weight * (breakdown[key] || 0);
  }
  return Math.round(sum / 100);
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

  const cleanupC = async () => {
    await q("DELETE FROM resumes WHERE user_id = 3");
    await q("DELETE FROM roadmap_resources WHERE milestone_id IN (SELECT id FROM roadmap_milestones WHERE user_id = 3)");
    await q("DELETE FROM roadmap_milestones WHERE user_id = 3");
    await q("DELETE FROM roadmaps WHERE user_id = 3");
    await q("DELETE FROM xp_transactions WHERE user_id = 3");
    await q("DELETE FROM activities WHERE user_id = 3");
    await q("DELETE FROM user_achievements WHERE user_id = 3");
  };

  // Start from a known-clean C account.
  await cleanupC();

  try {
    // ---------- R1: missing JWT -> 401 ----------
    r = await req("GET", "/api/resume");
    check("R1 missing JWT -> 401", r.status === 401, `${r.status}`);

    // ---------- R2: prefill from user + profile ----------
    r = await req("GET", "/api/resume/prefill", { token: tokenC });
    const pf = r.json?.data;
    check("R2a prefill -> 200 with user identity", r.status === 200 && pf?.fullName === "Student C" && pf.email === "c@student.com" && pf.phone === "+919810000003", JSON.stringify(pf));
    check("R2b no profile -> empty education/skills", Array.isArray(pf?.education) && pf.education.length === 0 && Array.isArray(pf.skills) && pf.skills.length === 0, JSON.stringify(pf));

    // ---------- R3: create weak resume ----------
    const weakPayload = {
      title: "Junior Developer Resume",
      fullName: "Student C",
      email: "c@student.com",
      phone: "+919810000003",
      education: [],
      skills: [],
      projects: [],
      experience: [],
      certifications: [],
      achievements: [],
    };
    r = await req("POST", "/api/resume", { token: tokenC, body: weakPayload });
    const weak = r.json?.data;
    check("R3a create -> 201", r.status === 201, `${r.status} ${JSON.stringify(r.json)}`);
    check("R3b DRAFT + v1 + score null", weak?.status === "DRAFT" && weak.versionCount === 1 && weak.score == null, JSON.stringify(weak));
    const weakId = weak?.id;
    check("R3c version snapshot v1 in DB", (await q("SELECT COUNT(*) AS n FROM resume_versions WHERE resume_id = ? AND version_number = 1", [weakId]))[0]?.n === 1, "no snapshot");

    // ---------- R4: list ----------
    r = await req("GET", "/api/resume", { token: tokenC });
    check("R4a list -> 1 resume", r.status === 200 && r.json?.data?.length === 1 && r.json.data[0].id === weakId, JSON.stringify(r.json?.data));

    // ---------- R5: cross-user access blocked ----------
    const cross = [
      ["GET", `/api/resume/${weakId}`],
      ["PUT", `/api/resume/${weakId}`],
      ["DELETE", `/api/resume/${weakId}`],
      ["POST", `/api/resume/${weakId}/analyze`],
      ["GET", `/api/resume/${weakId}/analysis`],
      ["GET", `/api/resume/${weakId}/analysis/history`],
      ["POST", `/api/resume/${weakId}/match-job`],
    ];
    for (const [m, p] of cross) {
      const rr = await req(m, p, { token: tokenB, body: m === "PUT" ? weakPayload : m === "POST" ? { jobDescription: "x" } : undefined });
      check(`R5 ${m} ${p} as B -> 404`, rr.status === 404, `${rr.status} ${JSON.stringify(rr.json)}`);
    }

    // ---------- R6: analyze weak resume (explainable, AI-enabled) ----------
    r = await req("POST", `/api/resume/${weakId}/analyze`, { token: tokenC });
    const wa = r.json?.data;
    check("R6a analyze -> 200", r.status === 200, `${r.status} ${JSON.stringify(r.json)}`);
    check("R6b breakdown keys complete", wa?.breakdown && ["keywordMatch", "skillsMatch", "experience", "projects", "education", "formatting", "contactInformation", "summary", "content"].every((k) => k in wa.breakdown), JSON.stringify(wa?.breakdown));
    check("R6c ATS == weighted sum of components", wa?.atsScore === recomputeAts(wa?.breakdown || {}), `ats=${wa?.atsScore} recomputed=${recomputeAts(wa?.breakdown || {})}`);
    check("R6d overall == 0.85*ATS + 0.15*summary", wa?.overallScore === Math.round(0.85 * wa?.atsScore + 0.15 * (wa?.breakdown?.summary || 0)), `overall=${wa?.overallScore}`);
    check("R6e feedback lists are arrays", Array.isArray(wa?.strengths) && Array.isArray(wa?.weaknesses) && Array.isArray(wa?.suggestions) && Array.isArray(wa?.matchedKeywords) && Array.isArray(wa?.missingKeywords) && Array.isArray(wa?.missingSkills), JSON.stringify({ s: wa?.strengths, w: wa?.weaknesses, m: wa?.missingSkills }));
    check("R6f weak resume has missing skills", (wa?.missingSkills?.length || 0) > 0, JSON.stringify(wa?.missingSkills));
    check("R6g AI flag honest (deterministic feedback always present)", typeof wa?.aiEnabled === "boolean" && (wa.aiEnabled ? wa.summaryFeedback != null : true) && (wa?.strengths?.length || 0) > 0, JSON.stringify({ ai: wa?.aiEnabled, fb: wa?.summaryFeedback, st: wa?.strengths }));
    r = await req("GET", `/api/resume/${weakId}`, { token: tokenC });
    check("R6h resume status ANALYZED + scores mirrored", r.json?.data?.status === "ANALYZED" && r.json.data.score === wa?.overallScore && r.json.data.atsScore === wa?.atsScore && r.json.data.analyzedAt != null, JSON.stringify({ s: r.json?.data?.status, sc: r.json?.data?.score, a: r.json?.data?.atsScore }));
    check("R6i analysis persisted in DB", (await q("SELECT COUNT(*) AS n FROM resume_analysis WHERE resume_id = ?", [weakId]))[0]?.n === 1, "no analysis row");
    check("R6j activity recorded", (await q("SELECT COUNT(*) AS n FROM activities WHERE user_id = 3 AND activity_type = 'RESUME_ANALYZED' AND reference_id = ?", [weakId]))[0]?.n === 1, "no activity");
    check("R6k RESUME_ANALYZED badge unlocked", (await q("SELECT COUNT(*) AS n FROM user_achievements ua JOIN achievements a ON a.id = ua.achievement_id WHERE ua.user_id = 3 AND a.code = 'RESUME_ANALYZED'"))[0]?.n === 1, "no badge");

    // ---------- R7: versioning (update -> v2, versions list, restore -> v3) ----------
    const v1Id = (await q("SELECT id FROM resume_versions WHERE resume_id = ? AND version_number = 1", [weakId]))[0]?.id;
    r = await req("PUT", `/api/resume/${weakId}`, { token: tokenC, body: { ...weakPayload, title: "Junior Developer Resume v2" } });
    check("R7a update -> 200, versionCount 2", r.status === 200 && r.json?.data?.versionCount === 2 && r.json.data.title === "Junior Developer Resume v2", JSON.stringify(r.json?.data));
    r = await req("GET", "/api/resume/versions", { token: tokenC });
    const versions = r.json?.data || [];
    check("R7b versions list -> [1,2] ascending", r.status === 200 && versions.length === 2 && versions[0].versionNumber === 1 && versions[1].versionNumber === 2, JSON.stringify(versions));
    r = await req("POST", `/api/resume/versions/${v1Id}/restore`, { token: tokenC });
    check("R7c restore v1 -> title back, v3", r.status === 200 && r.json?.data?.title === "Junior Developer Resume" && r.json.data.versionCount === 3, JSON.stringify(r.json?.data));
    r = await req("GET", "/api/resume/versions", { token: tokenC });
    check("R7d versions now [1,2,3]", (r.json?.data || []).length === 3, JSON.stringify(r.json?.data));

    // ---------- R8: create strong resume ----------
    const strongPayload = {
      title: "Full-Stack Java Developer Resume",
      fullName: "Student C",
      email: "c@student.com",
      phone: "+919810000003",
      location: "Kolkata, India",
      summary: "Final-year CSE student with hands-on experience building full-stack Java applications, REST APIs and database-driven systems.",
      careerObjective: "Seeking a Software Developer role applying Java, Spring Boot and MySQL skills.",
      githubUrl: "https://github.com/studentc",
      linkedinUrl: "https://linkedin.com/in/studentc",
      education: [{ institution: "Adamas University", degree: "B.Tech CSE", fieldOfStudy: "Computer Science", startDate: "2022-08-01", endDate: "2026-05-01", grade: "8.5 CGPA", description: "Pursuing B.Tech CSE at Adamas University" }],
      skills: [
        { skillName: "Java", category: "PROGRAMMING", proficiency: 85 },
        { skillName: "Spring Boot", category: "FRAMEWORK", proficiency: 80 },
        { skillName: "MySQL", category: "DATABASE", proficiency: 75 },
        { skillName: "REST API", category: "FRAMEWORK", proficiency: 80 },
        { skillName: "Git", category: "TOOLS", proficiency: 70 },
      ],
      projects: [
        { name: "Student Management System", description: "Built REST APIs with Spring Boot and reduced API response time by 30% through query optimization.", technologies: ["Java", "Spring Boot", "MySQL", "REST API"], githubUrl: "https://github.com/studentc/sms", liveUrl: "", startDate: "2024-06-01", endDate: "2024-09-01" },
        { name: "Task Tracker", description: "Implemented authentication with JWT and automated deployment with CI/CD.", technologies: ["Java", "REST API"], githubUrl: "https://github.com/studentc/tasks", liveUrl: "", startDate: "2025-01-01", endDate: "2025-03-01" },
      ],
      experience: [
        { company: "TechCorp", role: "Software Developer Intern", location: "Kolkata", startDate: "2025-05-01", endDate: "2025-07-01", currentlyWorking: false, description: "Developed and optimized backend services, improving throughput by 40%; wrote unit tests covering 85% of core modules." },
      ],
      certifications: [{ name: "Spring Professional", issuer: "VMware", issueDate: "2025-02-01", credentialUrl: "https://cert.example", description: "" }],
      achievements: [{ title: "Hackathon Winner", description: "Won first place in a national hackathon", date: "2024-11-01" }],
    };
    r = await req("POST", "/api/resume", { token: tokenC, body: strongPayload });
    const strong = r.json?.data;
    check("R8a strong create -> 201", r.status === 201, `${r.status} ${JSON.stringify(r.json)}`);
    check("R8b children persisted", strong?.education?.length === 1 && strong.skills.length === 5 && strong.projects.length === 2 && strong.experience.length === 1 && strong.certifications.length === 1 && strong.achievements.length === 1, JSON.stringify({ e: strong?.education?.length, s: strong?.skills?.length, p: strong?.projects?.length, x: strong?.experience?.length, c: strong?.certifications?.length, a: strong?.achievements?.length }));
    const strongId = strong?.id;
    r = await req("POST", `/api/resume/${strongId}/analyze`, { token: tokenC });
    const sa = r.json?.data;
    check("R8c strong analyze -> 200", r.status === 200, `${r.status} ${JSON.stringify(r.json)}`);
    check("R8d strong ATS explainable", sa?.atsScore === recomputeAts(sa?.breakdown || {}), `ats=${sa?.atsScore} recomputed=${recomputeAts(sa?.breakdown || {})}`);
    check("R8e strong beats weak on ATS", sa?.atsScore > wa?.atsScore, `strong=${sa?.atsScore} weak=${wa?.atsScore}`);

    // ---------- R9: analysis history (user-wide endpoint) ----------
    r = await req("GET", "/api/resume/analysis/history", { token: tokenC });
    const histAll = r.json?.data || [];
    check("R9a history -> 2 analyses (weak + strong), newest first", r.status === 200 && histAll.length === 2 && histAll[0].atsScore === sa?.atsScore && histAll[1].atsScore === wa?.atsScore, JSON.stringify(histAll?.map((h) => h.atsScore)));
    r = await req("GET", `/api/resume/${weakId}/analysis`, { token: tokenC });
    check("R9c latest analysis endpoint matches", r.json?.data?.atsScore === wa?.atsScore, JSON.stringify(r.json?.data?.atsScore));

    // ---------- R10: job match (Java/Spring Boot/MySQL/Docker/AWS/REST API) ----------
    r = await req("POST", `/api/resume/${strongId}/match-job`, { token: tokenC, body: { jobDescription: "We need a developer with Java, Spring Boot, MySQL, Docker, AWS and REST API experience." } });
    const m = r.json?.data;
    check("R10a match -> 200", r.status === 200, `${r.status} ${JSON.stringify(r.json)}`);
    check("R10b 6 matched incl. Java, Spring Boot, MySQL, REST API (substring semantics: SQL inside MySQL, Spring inside Spring Boot)", (m?.matchedSkills?.length || 0) === 6 && ["Java", "Spring Boot", "MySQL", "REST API"].every((s) => m.matchedSkills.includes(s)), JSON.stringify(m?.matchedSkills));
    check("R10c missing Docker + AWS", (m?.missingSkills?.length || 0) === 2 && m.missingSkills.includes("Docker") && m.missingSkills.includes("AWS"), JSON.stringify(m?.missingSkills));
    check("R10d score 6/8 = 75", m?.matchScore === 75, `score=${m?.matchScore}`);
    check("R10e recommendations mention missing skills", Array.isArray(m?.recommendations) && m.recommendations.length === 2 && m.recommendations.some((x) => x.includes("Docker")), JSON.stringify(m?.recommendations));
    r = await req("POST", `/api/resume/${strongId}/match-job`, { token: tokenC, body: { jobDescription: "" } });
    check("R10f empty JD -> 400", r.status === 400, `${r.status} ${JSON.stringify(r.json)}`);

    // ---------- R11: dashboard integration ----------
    r = await req("GET", "/api/dashboard", { token: tokenC });
    const dashResume = r.json?.data?.resume;
    check("R11a dashboard resume available + ANALYZED", r.status === 200 && dashResume?.available === true && dashResume.status === "ANALYZED", JSON.stringify(dashResume));
    check("R11b dashboard score/ats present", dashResume?.score > 0 && dashResume?.atsScore > 0, JSON.stringify(dashResume));
    check("R11c dashboard missing skills from analysis", Array.isArray(dashResume?.missingSkills) && dashResume.missingSkills.length > 0, JSON.stringify(dashResume?.missingSkills));

    // ---------- R12: upload ----------
    const pdfBytes = makePdf("Alex Doe studentc.resume@example.com +919876543210 Python Machine Learning Data Analysis");
    r = await upload(tokenC, "student-c-resume.pdf", "application/pdf", pdfBytes);
    const up = r.json?.data;
    check("R12a upload PDF -> 200", r.status === 200, `${r.status} ${JSON.stringify(r.json)}`);
    check("R12b extracted text in summary (contains Python)", typeof up?.summary === "string" && up.summary.includes("Python") && up.summary.includes("Machine Learning"), JSON.stringify(up?.summary?.slice(0, 80)));
    check("R12c email/phone detected from extraction", up?.email === "studentc.resume@example.com" && up?.phone === "+919876543210", JSON.stringify({ e: up?.email, p: up?.phone }));
    check("R12d file row with extracted text", (await q("SELECT extracted_text FROM resume_files WHERE resume_id = ?", [up?.id]))[0]?.extracted_text?.includes("Machine Learning") === true, "no file row");
    const fileRes = await fetch(`${BASE}/api/resume/${up.id}/file`, { headers: { Authorization: `Bearer ${tokenC}` } });
    check("R12e download -> 200 PDF", fileRes.status === 200 && (fileRes.headers.get("Content-Type") || "").includes("pdf"), `${fileRes.status}`);
    r = await upload(tokenC, "notes.txt", "text/plain", Buffer.from("hello"));
    check("R12f txt rejected -> 400", r.status === 400, `${r.status} ${JSON.stringify(r.json)}`);
    r = await upload(tokenC, "virus.exe", "application/octet-stream", Buffer.from("MZ fake"));
    check("R12g exe rejected -> 400", r.status === 400, `${r.status} ${JSON.stringify(r.json)}`);
    r = await upload(tokenC, "fake.pdf", "application/pdf", Buffer.from("This is not a pdf at all"));
    check("R12h fake pdf (bad magic) -> 400", r.status === 400, `${r.status} ${JSON.stringify(r.json)}`);
    r = await upload(tokenC, "huge.pdf", "application/pdf", Buffer.alloc(11 * 1024 * 1024, 65));
    check("R12i oversized (11MB) -> 413", r.status === 413, `${r.status} ${JSON.stringify(r.json)}`);

    // ---------- R13: roadmap auto-complete integration ----------
    r = await req("POST", "/api/roadmap/generate", { token: tokenC });
    const roadmap = r.json?.data;
    check("R13a C roadmap generated", r.status === 201 && roadmap?.id != null, `${r.status} ${JSON.stringify(r.json)}`);
    const roadmapId = roadmap?.id;
    await q("UPDATE roadmap_milestones SET sequence = sequence + 1000 WHERE roadmap_id = ?", [roadmapId]);
    await q("INSERT INTO roadmap_milestones (roadmap_id, user_id, title, description, category, difficulty, estimated_hours, sequence, status, progress_percentage) VALUES (?, 3, 'Improve Resume ATS Score to 3', 'Boost your resume ATS score', 'RESUME', 'EASY', 2, 1, 'AVAILABLE', 0)", [roadmapId]);
    await q("INSERT INTO roadmap_milestones (roadmap_id, user_id, title, description, category, difficulty, estimated_hours, sequence, status, progress_percentage) VALUES (?, 3, 'Improve Resume ATS Score to 90', 'Reach an elite ATS score', 'RESUME', 'HARD', 8, 2, 'AVAILABLE', 0)", [roadmapId]);
    const resumeMs = (await q("SELECT id FROM roadmap_milestones WHERE roadmap_id = ? AND title LIKE 'Improve Resume ATS Score to 3'", [roadmapId]))[0]?.id;
    const resumeMsHard = (await q("SELECT id FROM roadmap_milestones WHERE roadmap_id = ? AND title LIKE 'Improve Resume ATS Score to 90'", [roadmapId]))[0]?.id;
    r = await req("POST", `/api/resume/${weakId}/analyze`, { token: tokenC });
    check("R13b re-analyze -> 200", r.status === 200, `${r.status}`);
    check("R13c threshold 3 milestone auto-completed (ATS 5 >= 3)", (await q("SELECT status FROM roadmap_milestones WHERE id = ?", [resumeMs]))[0]?.status === "COMPLETED", "not completed");
    check("R13d XP transaction for auto-complete", (await q("SELECT COUNT(*) AS n FROM xp_transactions WHERE user_id = 3 AND source = 'ROADMAP_MILESTONE_COMPLETED' AND reference_id = ?", [resumeMs]))[0]?.n === 1, "no xp");
    check("R13e threshold 90 milestone NOT completed (score < 90)", (await q("SELECT status FROM roadmap_milestones WHERE id = ?", [resumeMsHard]))[0]?.status === "AVAILABLE", "wrongly completed");
    r = await req("GET", "/api/resume/analysis/history", { token: tokenC });
    check("R13f history now 3 entries (weak x2, strong x1)", (r.json?.data || []).length === 3, JSON.stringify(r.json?.data?.length));

    // ---------- R14: validation ----------
    r = await req("POST", "/api/resume", { token: tokenC, body: { title: "", education: [], skills: [], projects: [], experience: [], certifications: [], achievements: [] } });
    check("R14a missing title -> 400", r.status === 400, `${r.status} ${JSON.stringify(r.json)}`);
    r = await req("POST", "/api/resume", { token: tokenC, body: { title: "Bad", education: [{ institution: "" }], skills: [], projects: [], experience: [], certifications: [], achievements: [] } });
    check("R14b empty institution -> 400", r.status === 400, `${r.status} ${JSON.stringify(r.json)}`);
    r = await req("POST", "/api/resume/999999/analyze", { token: tokenC });
    check("R14c analyze nonexistent -> 404", r.status === 404, `${r.status} ${JSON.stringify(r.json)}`);
    r = await req("GET", "/api/resume", { token: makeExpiredToken(3) });
    check("R14d expired JWT -> 401", r.status === 401, `${r.status}`);

    // ---------- R15: delete (soft) ----------
    r = await req("DELETE", `/api/resume/${weakId}`, { token: tokenC });
    check("R15a delete -> 200", r.status === 200, `${r.status} ${JSON.stringify(r.json)}`);
    check("R15b is_active=0 in DB", (await q("SELECT is_active FROM resumes WHERE id = ?", [weakId]))[0]?.is_active === 0, "still active");

    // ---------- R16: A untouched ----------
    r = await req("GET", "/api/resume", { token: tokenA });
    const aList = r.json?.data || [];
    check("R16a A has seeded resume, 82/78", r.status === 200 && aList.length === 1 && aList[0].title === "Software Developer Resume" && aList[0].score === 82 && aList[0].atsScore === 78 && aList[0].status === "ANALYZED", JSON.stringify({ n: aList.length, t: aList[0]?.title, s: aList[0]?.score, a: aList[0]?.atsScore }));

    // ---------- R17: restore C (clean for dashboard suite) ----------
    await cleanupC();
    r = await req("GET", "/api/dashboard", { token: tokenC });
    const d = r.json?.data;
    check("R17a C restored: no resume", d?.resume?.available === false, JSON.stringify(d?.resume));
    check("R17b C restored: no roadmap, xp 0, no activity/achievements", d?.roadmap?.hasRoadmap === false && d?.coding?.xp === 0 && d?.achievements?.length === 0 && d?.recentActivity?.length === 0, JSON.stringify({ xp: d?.coding?.xp, a: d?.achievements?.length, act: d?.recentActivity?.length }));
    check("R17c no orphan resume rows for C", (await q("SELECT (SELECT COUNT(*) FROM resumes WHERE user_id = 3) + (SELECT COUNT(*) FROM resume_analysis WHERE resume_id IN (SELECT id FROM resumes WHERE user_id = 3)) + (SELECT COUNT(*) FROM resume_versions WHERE resume_id IN (SELECT id FROM resumes WHERE user_id = 3)) AS n"))[0]?.n === 0, "orphans remain");
  } catch (err) {
    check("SUITE ERROR", false, String(err && err.stack ? err.stack : err));
  } finally {
    await cleanupC();
    await conn.end();
  }

  console.log(results.join("\n"));
  console.log(`\n${pass} passed, ${fail} failed`);
  process.exit(fail > 0 ? 1 : 0);
};

run();
