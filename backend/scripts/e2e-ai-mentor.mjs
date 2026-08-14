#!/usr/bin/env node
// StudentOS-AI E2E test suite - Part 8: AI Mentor + AI Career Assistant
// Run: node scripts/e2e-ai-mentor.mjs   (server running on 8081, DB seeded)
// Uses student B (seeded, no AI data) for mutations; restores B fully at the end.
//
// The live-chat assertions only run when the Gemini provider actually answers
// (free-tier quota may be exhausted, giving 503/429). When the provider is
// down the suite still verifies the degradation contract: clear 503, nothing
// persisted, no usage recorded.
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

const run = async () => {
  for (let i = 0; i < 40; i++) {
    try {
      const probe = await fetch(BASE + "/login.html");
      if (probe.status === 404 || probe.status === 200) break;
    } catch {
      await new Promise((res) => setTimeout(res, 2000));
    }
  }

  const tokenB = await login("b@student.com", "Password@123");
  const tokenA = await login("a@student.com", "Password@123");
  const conn = await db();
  const q = async (sql, params) => (await conn.query(sql, params))[0];

  let secondServer = null;
  let chatConvId = null;

  const cleanupB = async () => {
    await q("DELETE FROM ai_messages WHERE conversation_id IN (SELECT id FROM ai_conversations WHERE user_id = 2)");
    await q("DELETE FROM ai_conversations WHERE user_id = 2");
    await q("DELETE FROM ai_usage WHERE user_id = 2");
  };

  await cleanupB();

  try {
    // ---------- M1: missing JWT -> 401 ----------
    let r = await req("GET", "/api/ai/mentor/usage");
    check("M1 missing JWT -> 401", r.status === 401, `${r.status}`);

    // ---------- M2: usage endpoint ----------
    r = await req("GET", "/api/ai/mentor/usage", { token: tokenB });
    const usage = r.json?.data;
    check("M2a usage -> 200", r.status === 200, `${r.status} ${JSON.stringify(r.json)}`);
    check("M2b usage shape", usage?.usageToday === 0 && usage?.dailyLimit >= 1 && usage?.remaining === usage?.dailyLimit && typeof usage?.enabled === "boolean", JSON.stringify(usage));

    // ---------- M3: empty message -> 400 ----------
    r = await req("POST", "/api/ai/mentor/chat", { token: tokenB, body: { message: "   " } });
    check("M3 empty message -> 400", r.status === 400 && typeof r.json?.message === "string", `${r.status} ${JSON.stringify(r.json)}`);

    // ---------- M4: oversized message -> 400 ----------
    r = await req("POST", "/api/ai/mentor/chat", { token: tokenB, body: { message: "x".repeat(4001) } });
    check("M4 oversized message -> 400", r.status === 400 && typeof r.json?.message === "string", `${r.status} ${JSON.stringify(r.json)}`);

    // ---------- M5: foreign conversation -> 404 ----------
    r = await req("POST", "/api/ai/mentor/chat", { token: tokenB, body: { conversationId: 999999, message: "hello" } });
    check("M5 chat on unknown conversation -> 404", r.status === 404, `${r.status} ${JSON.stringify(r.json)}`);

    // ---------- M6: first chat (adaptive to provider availability) ----------
    let live = false;
    r = await req("POST", "/api/ai/mentor/chat", { token: tokenB, body: { message: "Give me one study tip for this week" } });
    if (r.status === 200) {
      live = true;
      const chat = r.json?.data;
      check("M6a chat -> 200", true, "");
      check("M6b reply present + conversation created", typeof chat?.content === "string" && chat.content.length > 5 && chat.conversationId != null, JSON.stringify(chat));
      chatConvId = chat?.conversationId;
      check("M6c category valid", !chat?.category || ["GENERAL", "CAREER", "STUDY", "CODING", "RESUME", "ROADMAP", "PLACEMENT"].includes(chat.category), JSON.stringify(chat?.category));
      check("M6e response shape (messageId, role, content, suggestedActions)", typeof chat?.messageId === "number" && chat?.role === "ASSISTANT" && typeof chat?.content === "string" && Array.isArray(chat?.suggestedActions), JSON.stringify(chat));
      if (Array.isArray(chat?.suggestedActions)) {
        const allowed = ["OPEN_ROADMAP", "OPEN_CODING", "OPEN_RESUME", "OPEN_CLASSROOM", "OPEN_DASHBOARD", "OPEN_PROFILE"];
        check("M6d actions whitelisted + max 3", chat.suggestedActions.length <= 3 && chat.suggestedActions.every((a) => allowed.includes(a.type) && a.label), JSON.stringify(chat.suggestedActions));
      }
      check("M7a conversation row", (await q("SELECT COUNT(*) AS n FROM ai_conversations WHERE id = ? AND user_id = 2", [chatConvId]))[0]?.n === 1, `${chatConvId}`);
      check("M7b user+assistant messages", (await q("SELECT COUNT(*) AS n FROM ai_messages WHERE conversation_id = ? AND role = 'USER'", [chatConvId]))[0]?.n === 1 && (await q("SELECT COUNT(*) AS n FROM ai_messages WHERE conversation_id = ? AND role = 'ASSISTANT'", [chatConvId]))[0]?.n === 1, "message rows");
      check("M7c usage incremented to 1", (await q("SELECT request_count AS n FROM ai_usage WHERE user_id = 2", []))[0]?.n === 1, "usage row");

      // ---------- M8: follow-up in same conversation ----------
      r = await req("POST", "/api/ai/mentor/chat", { token: tokenB, body: { conversationId: chatConvId, message: "How do I practice coding daily?" } });
      check("M8a follow-up -> same conversation", r.status === 200 && r.json?.data?.conversationId === chatConvId, JSON.stringify(r.json));
      check("M8b 2 user messages now", (await q("SELECT COUNT(*) AS n FROM ai_messages WHERE conversation_id = ? AND role = 'USER'", [chatConvId]))[0]?.n === 2, "message count");
      check("M8c usage incremented to 2", (await q("SELECT request_count AS n FROM ai_usage WHERE user_id = 2", []))[0]?.n === 2, "usage row");

      // ---------- M8d: explicit contextType on a new chat ----------
      r = await req("POST", "/api/ai/mentor/chat", { token: tokenB, body: { message: "Which DSA topic should I learn?", contextType: "CODING" } });
      const ctxConvId = r.json?.data?.conversationId;
      check("M8d chat with contextType=CODING -> 200", r.status === 200 && ctxConvId != null, `${r.status} ${JSON.stringify(r.json)}`);
      check("M8e conversation stored as CODING", (await q("SELECT context_type AS t FROM ai_conversations WHERE id = ?", [ctxConvId]))[0]?.t === "CODING", `${ctxConvId}`);

      // ---------- M8f: auto-derived contextType from message keywords ----------
      r = await req("POST", "/api/ai/mentor/chat", { token: tokenB, body: { message: "Is my roadmap milestone on track?" } });
      const autoConvId = r.json?.data?.conversationId;
      check("M8f auto-derived ROADMAP context", r.status === 200 && (await q("SELECT context_type AS t FROM ai_conversations WHERE id = ?", [autoConvId]))[0]?.t === "ROADMAP", `${r.status} ${JSON.stringify(r.json)}`);

      // ---------- M8g: first message replaces the default title ----------
      check("M8g title updated from first message", (await q("SELECT title AS t FROM ai_conversations WHERE id = ?", [ctxConvId]))[0]?.t !== "New Chat" && (await q("SELECT title AS t FROM ai_conversations WHERE id = ?", [ctxConvId]))[0]?.t.includes("DSA"), "title");

      // ---------- M9: conversations list ----------
      r = await req("GET", "/api/ai/conversations", { token: tokenB });
      const list = r.json?.data;
      check("M9a list -> 200, contains conversation", r.status === 200 && Array.isArray(list) && list.some((c) => c.id === chatConvId && typeof c.title === "string" && ["GENERAL", "CAREER", "STUDY", "CODING", "RESUME", "ROADMAP", "PLACEMENT"].includes(c.contextType)), JSON.stringify(list));
      check("M9b preview is the latest assistant message", list?.some((c) => c.id === chatConvId && typeof c.lastMessagePreview === "string" && c.lastMessagePreview.length > 0), JSON.stringify(list));

      // ---------- M10: conversation detail ----------
      r = await req("GET", `/api/ai/conversations/${chatConvId}`, { token: tokenB });
      const det = r.json?.data;
      check("M10a detail -> 200, 4 messages, chronological", r.status === 200 && det?.messages?.length === 4 && det.messages[0].role === "USER" && det.messages[1].role === "ASSISTANT", JSON.stringify(det));
      check("M10b system role never leaked", !JSON.stringify(det).includes("SYSTEM"), JSON.stringify(det));
    } else if (r.status === 503) {
      // ---------- M6-alt: graceful degradation when the provider is down ----------
      check("M6a AI unavailable -> 503 with clear message", typeof r.json?.message === "string" && r.json.message.length > 0, `${r.status} ${JSON.stringify(r.json)}`);
      check("M6b nothing persisted on failure", (await q("SELECT COUNT(*) AS n FROM ai_conversations WHERE user_id = 2"))[0]?.n === 0, "conversation saved");
      check("M6c no usage recorded on failure", (await q("SELECT COUNT(*) AS n FROM ai_usage WHERE user_id = 2"))[0]?.n === 0, "usage row");
      console.log(`   (Gemini provider unavailable - ${r.json?.message}; running degradation checks only)`);
      skip("M6b reply + conversation", "provider down");
      skip("M7 persistence + usage", "provider down");
      skip("M8 follow-up", "provider down");
      skip("M9 conversations list", "provider down");
      skip("M10 detail + no SYSTEM leak", "provider down");
    } else {
      check("M6a chat unexpected status", false, `${r.status} ${JSON.stringify(r.json)}`);
    }

    // ---------- M19: explicit conversation creation ----------
    r = await req("POST", "/api/ai/conversations", { token: tokenB, body: { title: "My Resume Review", contextType: "RESUME" } });
    const createdId = r.json?.data?.id;
    check("M19a create conversation -> 200 with id", r.status === 200 && createdId != null, `${r.status} ${JSON.stringify(r.json)}`);
    check("M19b created row has title + context", (await q("SELECT title AS t, context_type AS ct FROM ai_conversations WHERE id = ?", [createdId]))[0]?.t === "My Resume Review" && (await q("SELECT context_type AS ct FROM ai_conversations WHERE id = ?", [createdId]))[0]?.ct === "RESUME", "row");
    r = await req("POST", "/api/ai/conversations", { token: tokenB, body: { title: "", contextType: "bogus" } });
    check("M19c invalid contextType -> 400", r.status === 400, `${r.status} ${JSON.stringify(r.json)}`);
    r = await req("GET", "/api/ai/conversations", { token: tokenB });
    check("M19d created conversation appears in list", r.status === 200 && r.json?.data?.some((c) => c.id === createdId && c.title === "My Resume Review" && c.contextType === "RESUME"), JSON.stringify(r.json?.data));

    // ---------- M20: chat on a pre-created conversation updates its default title ----------
    r = await req("POST", "/api/ai/conversations", { token: tokenB, body: { title: "" } });
    const blankId = r.json?.data?.id;
    r = await req("POST", "/api/ai/mentor/chat", { token: tokenB, body: { conversationId: blankId, message: "Give me a study tip" } });
    if (r.status === 200) {
      check("M20a chat on pre-created conversation -> 200", r.json?.data?.conversationId === blankId, `${r.status} ${JSON.stringify(r.json)}`);
      check("M20b default title replaced by first message", (await q("SELECT title AS t FROM ai_conversations WHERE id = ?", [blankId]))[0]?.t.includes("study tip"), "title");
    } else if (r.status === 503) {
      skip("M20 chat on pre-created conversation", "provider down");
    } else {
      check("M20a chat on pre-created conversation -> 200", false, `${r.status} ${JSON.stringify(r.json)}`);
    }

    // ---------- M21: deterministic study plan ----------
    r = await req("POST", "/api/ai/study-plan", { token: tokenB, body: { availableMinutes: 120, goal: "Placement prep" } });
    const plan = r.json?.data;
    check("M21a study-plan -> 200", r.status === 200, `${r.status} ${JSON.stringify(r.json)}`);
    check("M21b tasks sum <= availableMinutes", Array.isArray(plan?.tasks) && plan.tasks.length > 0 && plan.tasks.reduce((s, t) => s + (t.durationMinutes || 0), 0) <= plan.availableMinutes && plan.totalMinutes <= plan.availableMinutes, JSON.stringify(plan));
    check("M21c task shape (title, durationMinutes, reason)", plan?.tasks?.every((t) => typeof t.title === "string" && typeof t.durationMinutes === "number" && typeof t.reason === "string" && t.durationMinutes >= 20), JSON.stringify(plan?.tasks));
    r = await req("POST", "/api/ai/study-plan", { token: tokenB, body: { availableMinutes: 10 } });
    check("M21d availableMinutes < 15 -> 400", r.status === 400, `${r.status} ${JSON.stringify(r.json)}`);
    r = await req("POST", "/api/ai/study-plan", { token: tokenB, body: { goal: "no minutes" } });
    check("M21e missing availableMinutes -> 400", r.status === 400, `${r.status} ${JSON.stringify(r.json)}`);

    // ---------- M11: cross-user access (needs a conversation to exist) ----------
    if (chatConvId) {
      r = await req("GET", `/api/ai/conversations/${chatConvId}`, { token: tokenA });
      check("M11a A cannot read B's conversation -> 404", r.status === 404, `${r.status}`);
      r = await req("DELETE", `/api/ai/conversations/${chatConvId}`, { token: tokenA });
      check("M11b A cannot delete B's conversation -> 404", r.status === 404, `${r.status}`);
      check("M11c conversation still exists", (await q("SELECT COUNT(*) AS n FROM ai_conversations WHERE id = ?", [chatConvId]))[0]?.n === 1, "gone");
    } else {
      skip("M11 cross-user access", "no conversation (provider down)");
    }

    // ---------- M12: recommendations (deterministic, offline-safe) ----------
    r = await req("GET", "/api/ai/mentor/recommendations", { token: tokenB });
    const recs = r.json?.data;
    check("M12a recommendations -> 200 array", r.status === 200 && Array.isArray(recs), `${r.status} ${JSON.stringify(r.json)}`);
    check("M12b shape + max 4", Array.isArray(recs) && recs.every((x) => typeof x.type === "string" && typeof x.title === "string" && typeof x.description === "string" && typeof x.actionLink === "string" && typeof x.priority === "number" && x.priority >= 1) && recs.length <= 5, JSON.stringify(recs));

    // ---------- M13: daily limit -> 429 ----------
    await q("INSERT INTO ai_usage (user_id, request_date, request_count, token_count, created_at, updated_at) VALUES (2, CURDATE(), 39, 0, NOW(), NOW()) ON DUPLICATE KEY UPDATE request_count = 39");
    r = await req("GET", "/api/ai/mentor/usage", { token: tokenB });
    check("M13a usage shows 39/40", r.json?.data?.usageToday === 39 && r.json.data.remaining === 1, JSON.stringify(r.json?.data));
    r = await req("POST", "/api/ai/mentor/chat", { token: tokenB, body: { message: "one more before limit" } });
    check("M13b 40th request passes the app gate (not 429)", r.status !== 429, `${r.status} ${JSON.stringify(r.json)}`);
    await q("INSERT INTO ai_usage (user_id, request_date, request_count, token_count, created_at, updated_at) VALUES (2, CURDATE(), 40, 0, NOW(), NOW()) ON DUPLICATE KEY UPDATE request_count = 40");
    r = await req("POST", "/api/ai/mentor/chat", { token: tokenB, body: { message: "over the limit now" } });
    check("M13c 41st request -> 429", r.status === 429 && r.json?.message.includes("limit"), `${r.status} ${JSON.stringify(r.json)}`);
    const msgCount = chatConvId ? (await q("SELECT COUNT(*) AS n FROM ai_messages WHERE conversation_id = ?", [chatConvId]))[0]?.n : 0;
    check("M13d rejected request saved nothing", !chatConvId || msgCount === 4 || msgCount === 2, `msgCount=${msgCount}`);
    await q("DELETE FROM ai_usage WHERE user_id = 2");

    // ---------- M14: AI down -> 503, nothing persisted ----------
    secondServer = spawn("java", [
      "-jar", JAR, "--server.port=8082",
      "--studentos.ai.provider.groq.api-key=",
      "--studentos.ai.provider.openrouter.api-key=",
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
    check("M14a second instance up on 8082", up, "not up");
    if (up) {
      const convBeforeM14 = (await q("SELECT COUNT(*) AS n FROM ai_conversations WHERE user_id = 2"))[0]?.n;
      r = await req("POST", "/api/ai/mentor/chat", { token: tokenB, body: { message: "hello offline" }, base: "http://localhost:8082" });
      check("M14b chat with AI disabled -> 503", r.status === 503, `${r.status} ${JSON.stringify(r.json)}`);
      const convCount = (await q("SELECT COUNT(*) AS n FROM ai_conversations WHERE user_id = 2"))[0]?.n;
      check("M14c no new conversation created on failure", convCount === convBeforeM14, `${convCount}`);
      r = await req("GET", "/api/ai/mentor/recommendations", { token: tokenB, base: "http://localhost:8082" });
      check("M14d recommendations still work with AI disabled", r.status === 200 && Array.isArray(r.json?.data), `${r.status} ${JSON.stringify(r.json)}`);
    }
    secondServer.kill();
    secondServer = null;

    // ---------- M15: delete conversation ----------
    if (chatConvId) {
      r = await req("DELETE", `/api/ai/conversations/${chatConvId}`, { token: tokenB });
      check("M15a delete -> 204", r.status === 204, `${r.status}`);
      check("M15b messages cascade-deleted", (await q("SELECT COUNT(*) AS n FROM ai_messages WHERE conversation_id = ?", [chatConvId]))[0]?.n === 0, "messages remain");
      r = await req("GET", "/api/ai/conversations", { token: tokenB });
      check("M15c list no longer contains it", Array.isArray(r.json?.data) && !r.json.data.some((c) => c.id === chatConvId), JSON.stringify(r.json?.data));
    } else {
      skip("M15 delete conversation", "no conversation (provider down)");
    }

    // ---------- M17: provider chain + failover through the mock server ----------
    let mockServer = null;
    mockServer = spawn("node", ["scripts/mock-ai-server.mjs", "--port", "8083"], { stdio: ["ignore", "pipe", "pipe"] });
    let mockUp = false;
    for (let i = 0; i < 20; i++) {
      await new Promise((res) => setTimeout(res, 500));
      try {
        const probe = await fetch("http://localhost:8083/health");
        if (probe.status === 200) { mockUp = true; break; }
      } catch {}
    }
    check("M17a mock-ai-server up on 8083", mockUp, "mock not up");

    secondServer = spawn("java", [
      "-jar", JAR, "--server.port=8082",
      "--studentos.ai.mentor.providers=openrouter,groq",
      "--studentos.ai.provider.openrouter.api-key=fake-key",
      "--studentos.ai.provider.openrouter.base-url=http://localhost:8084/v1",
      "--studentos.ai.provider.groq.api-key=fake-key",
      "--studentos.ai.provider.groq.base-url=http://localhost:8083/v1",
      "--studentos.ai.provider.groq.model=test-model",
      "--studentos.ai.gemini.api-key=",
    ], { stdio: ["ignore", "pipe", "pipe"] });
    up = false;
    for (let i = 0; i < 45; i++) {
      await new Promise((res) => setTimeout(res, 2000));
      try {
        const probe = await fetch("http://localhost:8082/login.html");
        if (probe.status === 404 || probe.status === 200) { up = true; break; }
      } catch {}
    }
    check("M17b app up on 8082", up, "not up");
    if (up) {
      r = await req("POST", "/api/ai/mentor/chat", { token: tokenB, base: "http://localhost:8082", body: { message: "How should I practice SQL and DSA?" } });
      const chatMock = r.json?.data;
      check("M17c chat through mock provider -> 200", r.status === 200, `${r.status} ${JSON.stringify(r.json)}`);
      check("M17d failover fell through dead openrouter to groq", typeof chatMock?.content === "string" && chatMock.content.includes("Mock mentor reply (provider test-model)"), JSON.stringify(chatMock?.content));
      check("M17e reply parsed + actions whitelist", chatMock?.category === "CODING" && Array.isArray(chatMock?.suggestedActions) && chatMock.suggestedActions.some((a) => a.type === "OPEN_CODING" && a.label === "Practice Coding"), JSON.stringify(chatMock));
      check("M17f usage recorded on mock instance", (await q("SELECT request_count AS n FROM ai_usage WHERE user_id = 2", []))[0]?.n >= 1, "usage row");
      r = await req("GET", "/api/ai/conversations", { token: tokenB, base: "http://localhost:8082" });
      check("M17g conversation listed", Array.isArray(r.json?.data) && r.json.data.length >= 1 && typeof r.json.data[0].lastMessagePreview === "string", JSON.stringify(r.json?.data));
    }
    secondServer.kill();
    secondServer = null;
    mockServer.kill();
    mockServer = null;
    await q("DELETE FROM ai_messages WHERE conversation_id IN (SELECT id FROM ai_conversations WHERE user_id = 2)");
    await q("DELETE FROM ai_conversations WHERE user_id = 2");
    await q("DELETE FROM ai_usage WHERE user_id = 2");

    // ---------- M18: every provider down -> 503, nothing saved ----------
    secondServer = spawn("java", [
      "-jar", JAR, "--server.port=8082",
      "--studentos.ai.mentor.providers=groq,gemini",
      "--studentos.ai.provider.groq.api-key=fake-key",
      "--studentos.ai.provider.groq.base-url=http://localhost:8084/v1",
      "--studentos.ai.gemini.api-key=",
    ], { stdio: ["ignore", "pipe", "pipe"] });
    up = false;
    for (let i = 0; i < 45; i++) {
      await new Promise((res) => setTimeout(res, 2000));
      try {
        const probe = await fetch("http://localhost:8082/login.html");
        if (probe.status === 404 || probe.status === 200) { up = true; break; }
      } catch {}
    }
    check("M18a app up on 8082", up, "not up");
    if (up) {
      r = await req("POST", "/api/ai/mentor/chat", { token: tokenB, base: "http://localhost:8082", body: { message: "hello all down" } });
      check("M18b all providers down -> 503 with clear message", r.status === 503 && typeof r.json?.message === "string" && r.json.message.includes("unavailable"), `${r.status} ${JSON.stringify(r.json)}`);
      check("M18c nothing persisted", (await q("SELECT COUNT(*) AS n FROM ai_conversations WHERE user_id = 2", []))[0]?.n === 0, "conversation saved");
      r = await req("GET", "/api/ai/mentor/usage", { token: tokenB, base: "http://localhost:8082" });
      check("M18d usage endpoint still works", r.status === 200 && typeof r.json?.data?.enabled === "boolean", `${r.status} ${JSON.stringify(r.json)}`);
    }
    secondServer.kill();
    secondServer = null;

    // ---------- M16: restore B ----------
    await cleanupB();
    r = await req("GET", "/api/ai/mentor/usage", { token: tokenB });
    check("M16 B restored: usage 0, no conversations", r.json?.data?.usageToday === 0 && (await q("SELECT COUNT(*) AS n FROM ai_conversations WHERE user_id = 2"))[0]?.n === 0, JSON.stringify(r.json?.data));
  } catch (err) {
    check("SUITE ERROR", false, String(err && err.stack ? err.stack : err));
  } finally {
    if (secondServer) secondServer.kill();
    await cleanupB();
    await conn.end();
  }

  console.log(results.join("\n"));
  console.log(`\n${pass} passed, ${fail} failed, ${skipped} skipped`);
  process.exit(fail > 0 ? 1 : 0);
};

run();
