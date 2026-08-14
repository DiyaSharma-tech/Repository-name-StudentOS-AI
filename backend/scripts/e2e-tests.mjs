#!/usr/bin/env node
// StudentOS-AI E2E test suite (auth 13 tests + profile + security)
// Run: node scripts/e2e-tests.mjs
import crypto from "node:crypto";
import { createRequire } from "node:module";
const require = createRequire("C:/Users/MSI PC/OneDrive/Desktop/Developement/Student AI/package.json");
const mysql = require("mysql2/promise");

const BASE = "http://localhost:8081";
const SECRET = process.env.JWT_SECRET;
if (!SECRET || !process.env.DB_PASSWORD) throw new Error("JWT_SECRET and DB_PASSWORD are required");

let pass = 0, fail = 0;
const results = [];

function check(name, cond, extra = "") {
  if (cond) { pass++; results.push(`PASS  ${name}`); }
  else { fail++; results.push(`FAIL  ${name}  ${extra}`); }
}

async function req(method, path, { body, token, cookie } = {}) {
  const headers = {};
  if (body) headers["Content-Type"] = "application/json";
  if (token) headers["Authorization"] = `Bearer ${token}`;
  if (cookie) headers["Cookie"] = cookie;
  const res = await fetch(BASE + path, { method, headers, body: body ? JSON.stringify(body) : undefined });
  let json = null;
  try { json = await res.json(); } catch {}
  return { status: res.status, json, setCookie: res.headers.get("set-cookie") };
}

function cookieFrom(setCookie) {
  if (!setCookie) return null;
  const m = setCookie.match(/refresh_token=([^;]+)/);
  return m ? `refresh_token=${m[1]}` : null;
}

function b64url(obj) { return Buffer.from(JSON.stringify(obj)).toString("base64url"); }
function makeToken(sub, role, expOffsetSec) {
  const now = Math.floor(Date.now() / 1000);
  const header = b64url({ alg: "HS256", typ: "JWT" });
  const payload = b64url({ sub: String(sub), role, iat: now, exp: now + expOffsetSec });
  const sig = crypto.createHmac("sha256", Buffer.from(SECRET, "base64")).update(`${header}.${payload}`).digest("base64url");
  return `${header}.${payload}.${sig}`;
}

const run = async () => {
  // wait for server readiness
  for (let i = 0; i < 40; i++) {
    try {
      const probe = await fetch(BASE + "/login.html");
      if (probe.status === 404 || probe.status === 200) break; // static missing -> 404, but server is up
    } catch {
      await new Promise((res) => setTimeout(res, 2000));
    }
  }

  const suffix = Date.now().toString().slice(-8);
  const email = `e2e${suffix}@student.com`;
  const phone = `+9198${suffix}`;

  // ---------- AUTH TESTS ----------
  // T1 valid registration
  let r = await req("POST", "/api/auth/register", { body: { name: "E2E Tester", email, phone, password: "Password@123" } });
  check("T1 register valid -> 201", r.status === 201 && r.json?.success && r.json?.data?.role === "STUDENT" && !("passwordHash" in r.json.data), JSON.stringify(r.json));

  // T2 duplicate email
  r = await req("POST", "/api/auth/register", { body: { name: "E2E Tester", email, phone: "+919899999999", password: "Password@123" } });
  check("T2 duplicate email -> 409", r.status === 409 && r.json?.message === "Email address is already registered", JSON.stringify(r.json));

  // T3 duplicate phone
  r = await req("POST", "/api/auth/register", { body: { name: "E2E Tester", email: `other${suffix}@student.com`, phone, password: "Password@123" } });
  check("T3 duplicate phone -> 409", r.status === 409 && r.json?.message === "Phone number is already registered", JSON.stringify(r.json));

  // unverified user cannot login with email (freshly registered -> email_verified = false)
  r = await req("POST", "/api/auth/login", { body: { email, password: "Password@123" } });
  check("unverified email login -> 403", r.status === 403 && r.json?.message.includes("verify your email"), JSON.stringify(r.json));

  // OTP send (email)
  r = await req("POST", "/api/auth/email/send-otp", { body: { identifier: email } });
  const emailOtp = r.json?.data?.devOtp;
  check("email send-otp returns devOtp (DEV ONLY provider)", r.status === 200 && /^\d{6}$/.test(emailOtp || ""), JSON.stringify(r.json));

  // T11 incorrect OTP
  r = await req("POST", "/api/auth/email/verify-otp", { body: { identifier: email, code: "000000" } });
  check("T11 incorrect OTP rejected", r.status === 400 && r.json?.message === "Invalid OTP code", JSON.stringify(r.json));

  // correct verify
  r = await req("POST", "/api/auth/email/verify-otp", { body: { identifier: email, code: emailOtp } });
  check("email verify correct OTP -> success", r.status === 200 && r.json?.success, JSON.stringify(r.json));

  // T12 OTP reuse rejected
  r = await req("POST", "/api/auth/email/verify-otp", { body: { identifier: email, code: emailOtp } });
  check("T12 OTP reuse rejected", r.status === 400 && r.json?.message === "This OTP has already been used", JSON.stringify(r.json));

  // T13 excessive attempts (phone channel: 6 wrong attempts; 6th is blocked)
  await req("POST", "/api/auth/phone/send-otp", { body: { identifier: phone } });
  let blocked = false;
  for (let i = 0; i < 6; i++) {
    r = await req("POST", "/api/auth/phone/verify-otp", { body: { identifier: phone, code: "111111" } });
    if (i === 5) blocked = r.status === 400 && r.json?.message === "Too many attempts. Please request a new OTP";
  }
  check("T13 excessive OTP attempts -> blocked", blocked, JSON.stringify(r.json));
  r = await req("POST", "/api/auth/phone/verify-otp", { body: { identifier: phone, code: "123456" } });
  check("attempts stay blocked for correct code", r.status === 400 && r.json?.message === "Too many attempts. Please request a new OTP", JSON.stringify(r.json));

  // OTP resend rate-limit (fresh user has a pending OTP)
  r = await req("POST", "/api/auth/email/send-otp", { body: { identifier: email } });
  check("OTP resend rate-limit -> 429", r.status === 429, JSON.stringify(r.json));

  // phone OTP success path (Student B, fresh attempts, already phone verified)
  r = await req("POST", "/api/auth/phone/send-otp", { body: { identifier: "+919810000002" } });
  const phoneOtp = r.json?.data?.devOtp;
  check("phone send-otp -> 200 + devOtp", r.status === 200 && /^\d{6}$/.test(phoneOtp || ""), JSON.stringify(r.json));
  r = await req("POST", "/api/auth/phone/verify-otp", { body: { identifier: "+919810000002", code: phoneOtp } });
  check("phone verify correct OTP -> success", r.status === 200 && r.json?.success, JSON.stringify(r.json));

  // unverified email login already covered above (before OTP verification)

  // T4 wrong password (seeded Student A)
  r = await req("POST", "/api/auth/login", { body: { email: "a@student.com", password: "wrongpass" } });
  check("T4 wrong password -> 401", r.status === 401 && r.json?.message === "Invalid email or password", JSON.stringify(r.json));

  // T10 expired OTP: throwaway user -> send otp -> force-expire row in MySQL -> verify
  const expiredEmail = `exp${suffix}@student.com`;
  const expiredPhone = `+919877${suffix}`;
  await req("POST", "/api/auth/register", { body: { name: "Expiry Test", email: expiredEmail, phone: expiredPhone, password: "Password@123" } });
  r = await req("POST", "/api/auth/email/send-otp", { body: { identifier: expiredEmail } });
  const expiredOtp = r.json?.data?.devOtp;
  const conn = await mysql.createConnection({ host: process.env.DB_HOST || "localhost", port: Number(process.env.DB_PORT || 3306), user: process.env.DB_USERNAME || "root", password: process.env.DB_PASSWORD });
  // absolute past timestamp (24h ago from the client clock) -> immune to system clock leaps
  await conn.execute(
    "UPDATE studentos_ai.email_otps o JOIN studentos_ai.users u ON o.user_id = u.id SET o.expires_at = ? WHERE u.email = ?",
    [new Date(Date.now() - 24 * 3600 * 1000), expiredEmail]
  );
  r = await req("POST", "/api/auth/email/verify-otp", { body: { identifier: expiredEmail, code: expiredOtp } });
  check("T10 expired OTP rejected", r.status === 400 && r.json?.message === "This OTP has expired. Please request a new one", JSON.stringify(r.json));
  await conn.execute("DELETE FROM studentos_ai.users WHERE email = ?", [expiredEmail]);
  await conn.end();

  // T5/T7 invalid + missing JWT on /api/profile
  r = await req("GET", "/api/profile", {});
  check("T7 missing JWT -> 401", r.status === 401, JSON.stringify(r.json));
  r = await req("GET", "/api/profile", { token: "not.a.jwt" });
  check("T5 invalid JWT -> 401", r.status === 401, JSON.stringify(r.json));

  // T6 expired JWT
  const expired = makeToken(1, "STUDENT", -3600);
  r = await req("GET", "/api/profile", { token: expired });
  check("T6 expired JWT -> 401", r.status === 401, JSON.stringify(r.json));

  // ---------- LOGIN FLOWS ----------
  // email login as A
  let login = await req("POST", "/api/auth/login", { body: { email: "a@student.com", password: "Password@123" } });
  check("email login -> 200 with accessToken", login.status === 200 && login.json?.data?.accessToken && login.json?.data?.tokenType === "Bearer" && login.json?.data?.user?.role === "STUDENT", JSON.stringify(login.json));
  const tokenA = login.json?.data?.accessToken;
  const cookieA = cookieFrom(login.setCookie);
  check("login sets HttpOnly refresh cookie", !!cookieA);

  // T8 student accessing admin API -> 403
  r = await req("GET", "/api/admin/users", { token: tokenA });
  check("T8 student on admin API -> 403", r.status === 403, JSON.stringify(r.json));

  // admin login + admin API 200
  login = await req("POST", "/api/auth/login", { body: { email: "operator@studentos.com", password: "Admin@123" } });
  check("admin login works", login.status === 200 && login.json?.data?.user?.role === "ADMIN");
  r = await req("GET", "/api/admin/users", { token: login.json?.data?.accessToken });
  check("admin API -> 200", r.status === 200 && Array.isArray(r.json?.data));

  // /api/auth/me
  r = await req("GET", "/api/auth/me", { token: tokenA });
  check("GET /api/auth/me returns Student A", r.status === 200 && r.json?.data?.email === "a@student.com" && r.json?.data?.id === 1, JSON.stringify(r.json));

  // phone OTP login (seeded Student A, phone verified)
  r = await req("POST", "/api/auth/phone/send-login-otp", { body: { identifier: "+919810000001" } });
  const loginOtp = r.json?.data?.devOtp;
  check("send-login-otp -> 200 + devOtp", r.status === 200 && /^\d{6}$/.test(loginOtp || ""), JSON.stringify(r.json));
  r = await req("POST", "/api/auth/phone/verify-login-otp", { body: { identifier: "+919810000001", code: loginOtp } });
  check("phone+OTP login -> 200 + accessToken", r.status === 200 && r.json?.data?.accessToken && r.json?.data?.user?.email === "a@student.com", JSON.stringify(r.json));

  // refresh (T: rotation) with cookie from login
  r = await req("POST", "/api/auth/refresh", { cookie: cookieA });
  check("refresh token -> 200 + new accessToken", r.status === 200 && r.json?.data?.accessToken, JSON.stringify(r.json));
  const newCookie = cookieFrom(r.setCookie);
  check("refresh rotates token (new cookie)", !!newCookie && newCookie !== cookieA);

  // T9 revoked refresh token -> 401
  r = await req("POST", "/api/auth/logout", { token: tokenA, cookie: newCookie });
  check("logout -> 200", r.status === 200, JSON.stringify(r.json));
  r = await req("POST", "/api/auth/refresh", { cookie: newCookie });
  check("T9 revoked refresh token -> 401", r.status === 401 && r.json?.message === "Refresh token has been revoked", JSON.stringify(r.json));

  // ---------- PROFILE TESTS ----------
  // login B
  login = await req("POST", "/api/auth/login", { body: { email: "b@student.com", password: "Password@123" } });
  const tokenB = login.json?.data?.accessToken;

  // P1 Student A sees A's profile
  r = await req("GET", "/api/profile", { token: tokenA });
  check("P1 Student A gets own profile", r.status === 200 && r.json?.data?.name === "Student A" && r.json?.data?.college === "Adamas University" && r.json?.data?.skills?.includes("Java"), JSON.stringify(r.json));

  // P2 Student B sees B's profile
  r = await req("GET", "/api/profile", { token: tokenB });
  check("P2 Student B gets own profile", r.status === 200 && r.json?.data?.name === "Student B" && r.json?.data?.college === "Jadavpur University", JSON.stringify(r.json));

  // P3 userId tampering: query param + body + header ignored
  r = await req("GET", "/api/profile?userId=2", { token: tokenA });
  check("P3a ?userId=2 with A token still returns A", r.status === 200 && r.json?.data?.name === "Student A", JSON.stringify(r.json));
  r = await req("POST", "/api/profile", { token: tokenA, body: { userId: 2 } });
  check("P3b POST body userId is never read (405)", r.status === 405, JSON.stringify(r.json));
  const hdrs = new Headers(); // send X-User-Id header
  const res2 = await fetch(BASE + "/api/profile", { headers: { ...(tokenA ? { Authorization: `Bearer ${tokenA}` } : {}), "X-User-Id": "2" } });
  const json2 = await res2.json();
  check("P3c X-User-Id header ignored", res2.status === 200 && json2?.data?.name === "Student A", JSON.stringify(json2));

  // P4 missing profile -> 404
  login = await req("POST", "/api/auth/login", { body: { email: "c@student.com", password: "Password@123" } });
  r = await req("GET", "/api/profile", { token: login.json?.data?.accessToken });
  check("P4 no profile -> 404 message", r.status === 404 && r.json?.message === "Student profile not found", JSON.stringify(r.json));

  // P5 profile never exposes passwordHash / user_id
  r = await req("GET", "/api/profile", { token: tokenA });
  check("P5 no sensitive fields in profile", !JSON.stringify(r.json).includes("passwordHash") && !JSON.stringify(r.json).includes("userId") && !JSON.stringify(r.json).includes("user_id"), JSON.stringify(r.json));

  // cleanup registered users
  const conn2 = await mysql.createConnection({ host: process.env.DB_HOST || "localhost", port: Number(process.env.DB_PORT || 3306), user: process.env.DB_USERNAME || "root", password: process.env.DB_PASSWORD });
  await conn2.execute("DELETE FROM studentos_ai.users WHERE email IN (?, ?)", [email, expiredEmail]).catch(() => {});
  await conn2.end();

  console.log("\n===== RESULTS =====");
  console.log(results.join("\n"));
  console.log(`\nPASS: ${pass}  FAIL: ${fail}`);
  process.exit(fail ? 1 : 0);
};

run().catch((e) => { console.error("SUITE ERROR:", e); process.exit(1); });
