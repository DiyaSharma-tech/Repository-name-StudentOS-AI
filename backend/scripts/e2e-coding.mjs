#!/usr/bin/env node
// StudentOS-AI E2E test suite - Part 6: Coding Arena, Problem Solving & Gamification
// Run: node scripts/e2e-coding.mjs   (server running on 8081, DB seeded)
// Uses student C (clean account) for mutations; restores C and A fully at the end.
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
  return { status: res.status, json, headers: res.headers };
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

// ---------- Solutions (read stdin, print stdout) ----------
const BINARY_SEARCH_OK = `import java.util.*;
public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        int[] a = new int[n];
        for (int i = 0; i < n; i++) a[i] = sc.nextInt();
        int target = sc.nextInt();
        int lo = 0, hi = n - 1;
        while (lo <= hi) {
            int mid = (lo + hi) / 2;
            if (a[mid] == target) { System.out.println(mid); return; }
            if (a[mid] < target) lo = mid + 1; else hi = mid - 1;
        }
        System.out.println(-1);
    }
}`;

// passes all public samples (target always present) but returns lo (not -1)
// when the target is absent - hidden cases must catch it.
const BINARY_SEARCH_BROKEN = `import java.util.*;
public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        int[] a = new int[n];
        for (int i = 0; i < n; i++) a[i] = sc.nextInt();
        int target = sc.nextInt();
        int lo = 0, hi = n - 1;
        while (lo <= hi) {
            int mid = (lo + hi) / 2;
            if (a[mid] == target) { System.out.println(mid); return; }
            if (a[mid] < target) lo = mid + 1; else hi = mid - 1;
        }
        System.out.println(lo);
    }
}`;

const TWO_SUM_OK = `import java.util.*;
public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        int[] a = new int[n];
        for (int i = 0; i < n; i++) a[i] = sc.nextInt();
        int target = sc.nextInt();
        Map<Integer, Integer> seen = new HashMap<>();
        for (int i = 0; i < n; i++) {
            int need = target - a[i];
            if (seen.containsKey(need)) { System.out.println(seen.get(need) + " " + i); return; }
            seen.put(a[i], i);
        }
    }
}`;

const TWO_SUM_PY = `import sys

def main():
    data = sys.stdin.read().split()
    n = int(data[0])
    a = list(map(int, data[1:1 + n]))
    target = int(data[1 + n])
    seen = {}
    for i, v in enumerate(a):
        need = target - v
        if need in seen:
            print(seen[need], i)
            return
        seen[v] = i

main()`;

const VALID_PARENS_PY = `import sys

def main():
    s = sys.stdin.read().strip()
    stack = []
    pairs = {')': '(', ']': '[', '}': '{'}
    for ch in s:
        if ch in '([{':
            stack.append(ch)
        elif ch in pairs:
            if not stack or stack.pop() != pairs[ch]:
                print('false')
                return
    print('true' if not stack else 'false')

main()`;

const COIN_CHANGE_OK = `import java.util.*;
public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        int[] coins = new int[n];
        for (int i = 0; i < n; i++) coins[i] = sc.nextInt();
        int amount = sc.nextInt();
        int[] dp = new int[amount + 1];
        Arrays.fill(dp, Integer.MAX_VALUE / 2);
        dp[0] = 0;
        for (int i = 1; i <= amount; i++)
            for (int c : coins)
                if (c <= i) dp[i] = Math.min(dp[i], dp[i - c] + 1);
        System.out.println(dp[amount] >= Integer.MAX_VALUE / 2 ? -1 : dp[amount]);
    }
}`;

const TRAPPING_OK = `import java.util.*;
public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        int[] h = new int[n];
        for (int i = 0; i < n; i++) h[i] = sc.nextInt();
        int l = 0, r = n - 1, lm = 0, rm = 0, ans = 0;
        while (l < r) {
            if (h[l] < h[r]) { lm = Math.max(lm, h[l]); ans += lm - h[l]; l++; }
            else { rm = Math.max(rm, h[r]); ans += rm - h[r]; r--; }
        }
        System.out.println(ans);
    }
}`;

const PY_ECHO = `import sys
for line in sys.stdin.read().splitlines():
    print(line)`;

const COMPILE_ERROR = `import java.util.*;
public class Main {
    public static void main(String[] args) {
        this will not compile ((
    }
}`;

const run = async () => {
  const conn = await db();
  const q = async (sql, params) => {
    const [rows] = await conn.query(sql, params);
    return rows;
  };

  const cleanupC = async () => {
    await q("DELETE FROM coding_submissions WHERE user_id = 3");
    await q("DELETE FROM xp_transactions WHERE user_id = 3 AND source = 'CODING_PROBLEM_SOLVED'");
    await q("DELETE FROM user_coding_progress WHERE user_id = 3");
    await q("DELETE FROM coding_topic_progress WHERE user_id = 3");
    await q("DELETE FROM coding_activity_days WHERE user_id = 3");
    await q("DELETE FROM activities WHERE user_id = 3 AND activity_type = 'CODING_SOLVED'");
    await q("DELETE FROM user_achievements WHERE user_id = 3");
    await q("DELETE FROM coding_progress WHERE user_id = 3");
  };

  await cleanupC();
  const tokenA = await login("a@student.com", "Password@123");
  const tokenB = await login("b@student.com", "Password@123");
  const tokenC = await login("c@student.com", "Password@123");

  // ---------- C1: authentication ----------
  let r = await req("GET", "/api/coding/problems");
  check("C1a problems without token -> 401", r.status === 401, `${r.status}`);
  r = await req("GET", "/api/coding/progress");
  check("C1b progress without token -> 401", r.status === 401, `${r.status}`);
  r = await req("GET", "/api/coding/leaderboard");
  check("C1c leaderboard without token -> 401", r.status === 401, `${r.status}`);

  // ---------- C2: problem list ----------
  r = await req("GET", "/api/coding/problems?page=1&size=10", { token: tokenA });
  let d = r.json?.data;
  check("C2a list: 10 problems, page info", r.status === 200 && d.items.length === 10 && d.totalItems === 10 && d.totalPages === 1, JSON.stringify(d));
  check("C2b list ordered by displayOrder (Two Sum first)",
    d.items[0].title === "Two Sum" && d.items[9].title === "Sliding Window Maximum", JSON.stringify(d.items?.map((p) => p.title)));
  check("C2c item shape complete",
    d.items.every((p) => p.id && p.slug && p.title && p.difficulty && p.topic && typeof p.xpReward === "number" && typeof p.solved === "boolean"), JSON.stringify(d.items?.[0]));

  r = await req("GET", "/api/coding/problems?difficulty=EASY", { token: tokenA });
  check("C2d difficulty filter EASY -> 5", r.json?.data?.totalItems === 5, JSON.stringify(r.json?.data));
  r = await req("GET", "/api/coding/problems?topic=ARRAYS", { token: tokenA });
  check("C2e topic filter ARRAYS -> 5", r.json?.data?.totalItems === 5, JSON.stringify(r.json?.data));
  r = await req("GET", "/api/coding/problems?search=two", { token: tokenA });
  check("C2f search 'two' -> 1 (Two Sum)", r.json?.data?.totalItems === 1 && r.json?.data?.items?.[0]?.title === "Two Sum", JSON.stringify(r.json?.data));
  r = await req("GET", "/api/coding/problems?difficulty=NOPE", { token: tokenA });
  check("C2g invalid difficulty -> 400", r.status === 400, `${r.status}`);
  r = await req("GET", "/api/coding/problems", { token: tokenA });
  const twoSumForA = r.json?.data?.items?.find((p) => p.title === "Two Sum");
  const containerForA = r.json?.data?.items?.find((p) => p.title === "Container With Most Water");
  check("C2h A solved flags (Two Sum solved, Container not)",
    twoSumForA?.solved === true && containerForA?.solved === false, JSON.stringify({ twoSumForA, containerForA }));

  // ---------- C3: problem detail ----------
  r = await req("GET", "/api/coding/problems/1", { token: tokenA });
  d = r.json?.data;
  const detailJson = JSON.stringify(d);
  check("C3a detail fields", r.status === 200 && d.title === "Two Sum" && d.difficulty === "EASY" && d.topic === "ARRAYS" && d.xpReward === 10 && d.sampleInput && d.sampleOutput, JSON.stringify(d));
  check("C3b 3 languages with starter code",
    d.languages?.length === 3 && d.languages.every((l) => l.id && l.name && l.displayName && l.starterCode), JSON.stringify(d.languages));
  check("C3c A state on problem 1: solved, attempts 1",
    d.solved === true && d.attempts === 1, JSON.stringify({ solved: d.solved, attempts: d.attempts }));
  check("C3d no hidden-test leakage in detail",
    !detailJson.includes("hidden") && !detailJson.includes("expectedOutput") && !detailJson.includes("is_hidden"), detailJson.slice(0, 400));
  r = await req("GET", "/api/coding/problems/9999", { token: tokenA });
  check("C3e unknown problem -> 404", r.status === 404, `${r.status}`);

  // ---------- C4: run (sample tests only, nothing persisted) ----------
  r = await req("POST", "/api/coding/problems/5/run",
    { body: { languageId: 1, sourceCode: BINARY_SEARCH_OK }, token: tokenA });
  d = r.json?.data;
  check("C4a run correct binary search: all samples pass",
    r.status === 200 && d.accepted === true && d.cases.length === 3 && d.cases.every((c) => c.passed), JSON.stringify(d));

  r = await req("POST", "/api/coding/problems/5/run",
    { body: { languageId: 1, sourceCode: BINARY_SEARCH_BROKEN }, token: tokenC });
  d = r.json?.data;
  check("C4b run broken solution passes samples (bug only in hidden)",
    r.status === 200 && d.accepted === true && d.cases.length === 3, JSON.stringify(d));

  r = await req("GET", "/api/coding/submissions", { token: tokenC });
  const cSubsBefore = r.json?.data?.totalItems;
  r = await req("POST", "/api/coding/problems/1/run",
    { body: { languageId: 2, sourceCode: TWO_SUM_PY }, token: tokenC });
  d = r.json?.data;
  check("C4c run python two sum: accepted",
    r.status === 200 && d.accepted === true && d.cases.length === 3, JSON.stringify(d));
  r = await req("GET", "/api/coding/submissions", { token: tokenC });
  check("C4d run never persists a submission", r.json?.data?.totalItems === cSubsBefore,
    `before=${cSubsBefore} after=${r.json?.data?.totalItems}`);

  r = await req("POST", "/api/coding/problems/1/run",
    { body: { languageId: 1, sourceCode: COMPILE_ERROR }, token: tokenC });
  d = r.json?.data;
  check("C4e run compile error reported (not accepted)",
    r.status === 200 && d.accepted === false && d.cases?.[0]?.status === "COMPILATION_ERROR", JSON.stringify(d));

  // ---------- C5: submit + gamification (all via C) ----------
  r = await req("POST", "/api/coding/problems/1/submit",
    { body: { languageId: 1, sourceCode: TWO_SUM_OK }, token: tokenC });
  d = r.json?.data;
  check("C5a first solve: ACCEPTED 6/6, +10 XP, streak 1, FIRST_PROBLEM_SOLVED",
    r.status === 200 && d.status === "ACCEPTED" && d.testCasesPassed === 6 && d.testCasesTotal === 6 && d.score === 100 && d.xpEarned === 10 && d.solved === true && d.streak === 1 && d.achievementsUnlocked?.some((a) => a.code === "FIRST_PROBLEM_SOLVED"), JSON.stringify(d));

  r = await req("POST", "/api/coding/problems/1/submit",
    { body: { languageId: 1, sourceCode: TWO_SUM_OK }, token: tokenC });
  d = r.json?.data;
  check("C5b resubmit same problem: ACCEPTED but 0 XP, solved false (idempotent)", d.status === "ACCEPTED" && d.xpEarned === 0 && d.solved === false, JSON.stringify(d));

  r = await req("POST", "/api/coding/problems/5/submit",
    { body: { languageId: 1, sourceCode: BINARY_SEARCH_BROKEN }, token: tokenC });
  d = r.json?.data;
  check("C5c hidden tests catch sample-passing bug: WRONG_ANSWER 4/6, no XP",
    r.status === 200 && d.status === "WRONG_ANSWER" && d.testCasesPassed === 4 && d.testCasesTotal === 6 && d.xpEarned === 0 && d.solved === false, JSON.stringify(d));

  r = await req("POST", "/api/coding/problems/2/submit",
    { body: { languageId: 2, sourceCode: VALID_PARENS_PY }, token: tokenC });
  d = r.json?.data;
  check("C5d python submit valid parentheses: ACCEPTED 7/7, +10 XP, no new achievements",
    r.status === 200 && d.status === "ACCEPTED" && d.testCasesPassed === 7 && d.xpEarned === 10 && d.achievementsUnlocked?.length === 0, JSON.stringify(d));

  r = await req("POST", "/api/coding/problems/8/submit",
    { body: { languageId: 1, sourceCode: COIN_CHANGE_OK }, token: tokenC });
  d = r.json?.data;
  check("C5e medium solve: +20 XP, FIRST_MEDIUM_SOLVED unlocked",
    r.status === 200 && d.status === "ACCEPTED" && d.xpEarned === 20 && d.achievementsUnlocked?.some((a) => a.code === "FIRST_MEDIUM_SOLVED"), JSON.stringify(d));

  r = await req("POST", "/api/coding/problems/9/submit",
    { body: { languageId: 1, sourceCode: TRAPPING_OK }, token: tokenC });
  d = r.json?.data;
  check("C5f hard solve: +30 XP, FIRST_HARD_SOLVED unlocked",
    r.status === 200 && d.status === "ACCEPTED" && d.xpEarned === 30 && d.achievementsUnlocked?.some((a) => a.code === "FIRST_HARD_SOLVED"), JSON.stringify(d));

  r = await req("GET", "/api/dashboard", { token: tokenC });
  d = r.json?.data;
  check("C5g C dashboard reflects arena: solved 5, xp 70, level 1, streak 1",
    d?.coding?.problemsSolved === 5 && d.coding.xp === 70 && d.coding.level === 1 && d.coding.currentStreak === 1, JSON.stringify(d?.coding));

  r = await req("GET", "/api/coding/progress", { token: tokenC });
  d = r.json?.data;
  check("C5h C progress: solved 4, attempted 5, xp 70, streak 1, longest 1",
    d.solved === 4 && d.attempted === 5 && d.xp === 70 && d.level === 1 && d.streak === 1 && d.longestStreak === 1 && d.totalProblems === 10, JSON.stringify(d));
  const arrTopic = d.topics?.find((t) => t.topic === "ARRAYS");
  const searchTopic = d.topics?.find((t) => t.topic === "SEARCHING");
  check("C5i topic progress: ARRAYS 2/5, SEARCHING 0/1",
    arrTopic?.solved === 2 && arrTopic?.total === 5 && searchTopic?.solved === 0 && searchTopic?.total === 1, JSON.stringify(d.topics));
  check("C5j activity calendar has today with 4 solves",
    d.activity?.some((a) => a.solved === 4), JSON.stringify(d.activity));

  // ---------- C6: submissions (ownership) ----------
  r = await req("GET", "/api/coding/submissions?problemId=1", { token: tokenC });
  d = r.json?.data;
  check("C6a filter by problem: 2 submissions for problem 1",
    d.totalItems === 2 && d.items.length === 2 && d.items.every((s) => s.problemId === 1 && s.problemTitle === "Two Sum"), JSON.stringify(d));
  const cSubmissionId = d.items[0].id;
  check("C6b list rows hide source code", d.items.every((s) => s.sourceCode === undefined || s.sourceCode === null), JSON.stringify(d.items[0]));

  r = await req("GET", "/api/coding/submissions", { token: tokenA });
  d = r.json?.data;
  check("C6c A sees only own submissions (48 seeded + 0 new yet)",
    d.totalItems === 48 && !d.items.some((s) => s.id === cSubmissionId), `${d.totalItems}`);
  check("C6d A cannot fetch C's submission -> 404",
    (await req("GET", `/api/coding/submissions/${cSubmissionId}`, { token: tokenA })).status === 404, "leak");

  r = await req("GET", `/api/coding/submissions/${cSubmissionId}`, { token: tokenC });
  d = r.json?.data;
  check("C6e owner sees detail with source code",
    r.status === 200 && d.id === cSubmissionId && d.sourceCode?.includes("HashMap"), JSON.stringify({ id: d?.id, has: !!d?.sourceCode }));

  // ---------- C7: A solves a hard problem (dashboard integration) ----------
  r = await req("POST", "/api/coding/problems/9/submit",
    { body: { languageId: 1, sourceCode: TRAPPING_OK }, token: tokenA });
  d = r.json?.data;
  check("C7a A solves Trapping Rain Water: +30 XP, FIRST_HARD_SOLVED",
    r.status === 200 && d.status === "ACCEPTED" && d.xpEarned === 30 && d.achievementsUnlocked?.some((a) => a.code === "FIRST_HARD_SOLVED"), JSON.stringify(d));

  r = await req("GET", "/api/dashboard", { token: tokenA });
  d = r.json?.data;
  check("C7b A dashboard: solved 36, xp 1415, level 6, streak 7 unchanged",
    d?.coding?.problemsSolved === 36 && d.coding.xp === 1415 && d.coding.level === 6 && d.coding.currentStreak === 7, JSON.stringify(d?.coding));

  r = await req("GET", "/api/coding/progress", { token: tokenA });
  d = r.json?.data;
  check("C7c A progress: solved 7, ARRAYS 3/5",
    d.solved === 7 && d.topics?.find((t) => t.topic === "ARRAYS")?.solved === 3, JSON.stringify({ solved: d.solved, topics: d.topics }));

  // ---------- C8: recommendations ----------
  r = await req("GET", "/api/coding/recommendations", { token: tokenC });
  d = r.json?.data;
  check("C8a C gets 3 recommendations, none already solved",
    Array.isArray(d) && d.length === 3 && d.every((rec) => ![1, 2, 8, 9].includes(rec.problemId) && rec.title && rec.reason), JSON.stringify(d));
  check("C8b recommendation fields complete",
    d.every((rec) => rec.problemId && rec.title && rec.difficulty && rec.topic && rec.xpReward && rec.reason), JSON.stringify(d));
  check("C8c weakest (0% mastered) topics recommended first (STRINGS 0/2)",
    d[0]?.reason?.includes("STRINGS") && d[1]?.reason?.includes("SEARCHING"), JSON.stringify(d));

  r = await req("GET", "/api/coding/recommendations", { token: tokenA });
  d = r.json?.data;
  const aSolved = new Set((await q("SELECT problem_id FROM user_coding_progress WHERE user_id = 1 AND solved = 1")).map((x) => x.problem_id));
  check("C8d A recommendations all unsolved by A",
    Array.isArray(d) && d.length === 3 && d.every((rec) => !aSolved.has(rec.problemId)), JSON.stringify(d));

  // ---------- C9: leaderboard ----------
  r = await req("GET", "/api/coding/leaderboard", { token: tokenC });
  d = r.json?.data;
  const entries = d?.entries || [];
  check("C9a leaderboard top: A #1 (1415), B #2 (225), C #3 (70)",
    entries[0]?.rank === 1 && entries[0]?.xp === 1415 && entries[0]?.level === 6 &&
    entries[1]?.rank === 2 && entries[1]?.xp === 225 && entries[1]?.level === 1 &&
    entries[2]?.rank === 3 && entries[2]?.xp === 70, JSON.stringify(entries));
  check("C9b myRank for C is 3", d?.myRank === 3, JSON.stringify(d));
  const keys = entries[0] ? Object.keys(entries[0]).sort().join(",") : "";
  const entryJson = JSON.stringify(entries);
  check("C9c only rank/displayName/xp/level exposed - no email/phone",
    keys === "displayName,level,rank,xp" && !entryJson.includes("email") && !entryJson.includes("phone"), keys + " | " + entryJson.slice(0, 200));
  check("C9d display names shown",
    entries[0]?.displayName && entries[1]?.displayName && entries[2]?.displayName, JSON.stringify(entries.map((e) => e.displayName)));

  // ---------- C10: rate limiting + limits ----------
  let got429 = false;
  let retryAfter = null;
  for (let i = 0; i < 26; i++) {
    const res = await req("POST", "/api/coding/problems/3/run",
      { body: { languageId: 2, sourceCode: PY_ECHO }, token: tokenC });
    if (res.status === 429) { got429 = true; retryAfter = res.headers?.get?.("retry-after"); break; }
    if (i === 25) break;
  }
  check("C10a run burst hits 429 rate limit", got429, "no 429 seen");
  check("C10b 429 carries Retry-After header", got429 && retryAfter === "60", `retry-after=${retryAfter}`);

  r = await req("POST", "/api/coding/problems/1/run",
    { body: { languageId: 1, sourceCode: "x".repeat(100001) }, token: tokenB });
  check("C10c oversized source -> 400", r.status === 400, `${r.status} ${JSON.stringify(r.json)}`);

  r = await req("POST", "/api/coding/problems/1/submit",
    { body: { languageId: 999, sourceCode: TWO_SUM_OK }, token: tokenC });
  check("C10d unknown language -> 404", r.status === 404, `${r.status}`);
  r = await req("POST", "/api/coding/problems/9999/run",
    { body: { languageId: 1, sourceCode: TWO_SUM_OK }, token: tokenC });
  check("C10e unknown problem -> 404", r.status === 404, `${r.status}`);
  r = await req("POST", "/api/coding/problems/1/run",
    { body: { languageId: 1, sourceCode: "" }, token: tokenC });
  check("C10f empty source -> 400", r.status === 400, `${r.status}`);

  // ---------- C11: restore A and C to seed state ----------
  await q("DELETE FROM coding_submissions WHERE user_id = 1 AND problem_id = 9");
  await q("DELETE FROM xp_transactions WHERE user_id = 1 AND source = 'CODING_PROBLEM_SOLVED' AND reference_id = 9");
  await q("DELETE FROM user_coding_progress WHERE user_id = 1 AND problem_id = 9");
  await q("UPDATE coding_topic_progress SET solved_count = 2 WHERE user_id = 1 AND topic = 'ARRAYS'");
  await q("UPDATE coding_activity_days SET problems_solved = 1 WHERE user_id = 1 AND activity_date = CURDATE()");
  await q("DELETE FROM activities WHERE user_id = 1 AND activity_type = 'CODING_SOLVED' AND reference_id = 9");
  await q("DELETE FROM user_achievements WHERE user_id = 1 AND achievement_id IN (15, 19, 20, 21)");
  await cleanupC();

  r = await req("GET", "/api/dashboard", { token: tokenA });
  d = r.json?.data;
  check("C11a A restored: solved 35, xp 1385, streak 7, achievements 4",
    d?.coding?.problemsSolved === 35 && d.coding.xp === 1385 && d.coding.currentStreak === 7 && d.achievements?.length === 4, JSON.stringify({ coding: d?.coding, ach: d?.achievements?.length }));

  r = await req("GET", "/api/dashboard", { token: tokenC });
  d = r.json?.data;
  check("C11b C restored: solved 0, xp 0, level 1, streak 0, achievements 0",
    d?.coding?.problemsSolved === 0 && d.coding.xp === 0 && d.coding.level === 1 && d.coding.currentStreak === 0 && d.achievements?.length === 0 && d.recentActivity?.length === 0, JSON.stringify({ coding: d?.coding, ach: d?.achievements?.length, act: d?.recentActivity?.length }));

  const orphans = (await q(
    "SELECT (SELECT COUNT(*) FROM coding_submissions WHERE user_id = 3) + (SELECT COUNT(*) FROM xp_transactions WHERE user_id = 3) + (SELECT COUNT(*) FROM user_coding_progress WHERE user_id = 3) + (SELECT COUNT(*) FROM coding_topic_progress WHERE user_id = 3) + (SELECT COUNT(*) FROM coding_activity_days WHERE user_id = 3) + (SELECT COUNT(*) FROM coding_progress WHERE user_id = 3) AS n"))[0]?.n;
  check("C11c no orphan rows for C", orphans === 0, `orphans=${orphans}`);
  const bStreak = (await q("SELECT current_streak FROM coding_progress WHERE user_id = 2"))[0]?.current_streak;
  check("C11d B untouched (streak 2)", bStreak === 2, `streak=${bStreak}`);

  await conn.end();

  // ---------- report ----------
  console.log("\n=== Coding Arena E2E Results ===");
  results.forEach((line) => console.log(line));
  console.log(`\n${pass} passed, ${fail} failed`);
  process.exit(fail > 0 ? 1 : 0);
};

run().catch((err) => {
  console.error(err);
  process.exit(1);
});
