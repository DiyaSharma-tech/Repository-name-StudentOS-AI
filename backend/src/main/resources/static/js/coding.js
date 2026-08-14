if (!auth.requireAuthentication()) {
  // redirected to login
} else {
  initCoding();
}

const TOPICS = [
  "ARRAYS", "STRINGS", "LINKED_LIST", "STACK", "QUEUE", "TREE", "GRAPH",
  "DP", "GREEDY", "SEARCHING", "SORTING",
];

let currentPage = 1;
let totalPages = 1;
let allLoadedProblems = [];

function initCoding() {
  document.getElementById("logout-btn").addEventListener("click", () => auth.logout());

  // Tabs
  document.getElementById("tab-problems").addEventListener("click", () => switchTab("problems"));
  document.getElementById("tab-recommendations").addEventListener("click", () => switchTab("recommendations"));
  document.getElementById("tab-progress").addEventListener("click", () => switchTab("progress"));
  document.getElementById("tab-submissions-global").addEventListener("click", () => switchTab("submissions"));
  document.getElementById("tab-leaderboard").addEventListener("click", () => switchTab("leaderboard"));

  // Filters
  document.getElementById("apply-filter-btn").addEventListener("click", () => {
    currentPage = 1;
    loadProblems();
  });
  document.getElementById("reset-filter-btn").addEventListener("click", () => {
    document.getElementById("search-input").value = "";
    document.getElementById("difficulty-select").value = "";
    document.getElementById("topic-select").value = "";
    document.getElementById("status-select").value = "";
    currentPage = 1;
    loadProblems();
  });

  document.getElementById("prev-page").addEventListener("click", () => {
    if (currentPage > 1) { currentPage--; loadProblems(); }
  });
  document.getElementById("next-page").addEventListener("click", () => {
    if (currentPage < totalPages) { currentPage++; loadProblems(); }
  });
  document.getElementById("search-input").addEventListener("keydown", (e) => {
    if (e.key === "Enter") { currentPage = 1; loadProblems(); }
  });

  document.getElementById("refresh-global-sub-btn").addEventListener("click", loadGlobalSubmissions);

  const topicSelect = document.getElementById("topic-select");
  TOPICS.forEach((t) => {
    const opt = document.createElement("option");
    opt.value = t;
    opt.textContent = t.replace(/_/g, " ");
    topicSelect.appendChild(opt);
  });

  loadOverviewStats();
  loadProblems();
}

function switchTab(tab) {
  const tabs = {
    problems: "tab-problems",
    recommendations: "tab-recommendations",
    progress: "tab-progress",
    submissions: "tab-submissions-global",
    leaderboard: "tab-leaderboard"
  };
  const views = {
    problems: "view-problems",
    recommendations: "view-recommendations",
    progress: "view-progress",
    submissions: "view-submissions-global",
    leaderboard: "view-leaderboard"
  };

  for (const [key, btnId] of Object.entries(tabs)) {
    document.getElementById(btnId).classList.toggle("active", key === tab);
    document.getElementById(views[key]).classList.toggle("hidden", key !== tab);
  }

  if (tab === "recommendations") loadRecommendations();
  if (tab === "progress") loadProgress();
  if (tab === "submissions") loadGlobalSubmissions();
  if (tab === "leaderboard") loadLeaderboard();
}

async function loadOverviewStats() {
  try {
    const res = await api.get("/api/coding/progress");
    const p = res.data;
    if (!p) return;

    document.getElementById("stat-solved").textContent = p.problemsSolved ?? 0;
    document.getElementById("stat-easy").textContent = p.easySolved ?? 0;
    document.getElementById("stat-medium").textContent = p.mediumSolved ?? 0;
    document.getElementById("stat-hard").textContent = p.hardSolved ?? 0;
    document.getElementById("stat-streak").textContent = `${p.streakDays ?? 0} 🔥`;
    document.getElementById("stat-xp").textContent = p.totalXp ?? 0;

    const acc = p.accuracyPercentage ?? (p.problemsAttempted > 0 ? Math.round((p.problemsSolved / p.problemsAttempted) * 100) : 0);
    document.getElementById("stat-accuracy").textContent = `${acc}%`;
  } catch (err) {
    console.warn("Could not load stats overview:", err);
  }
}

async function loadProblems() {
  const list = document.getElementById("problems-list");
  list.innerHTML = '<div class="state-box"><div class="spinner"></div><p>Loading problem set...</p></div>';

  const search = document.getElementById("search-input").value.trim();
  const difficulty = document.getElementById("difficulty-select").value;
  const topic = document.getElementById("topic-select").value;
  const statusFilter = document.getElementById("status-select").value;

  const params = new URLSearchParams({ page: currentPage, size: 20 });
  if (search) params.set("search", search);
  if (difficulty) params.set("difficulty", difficulty);
  if (topic) params.set("topic", topic);

  try {
    const res = await api.get("/api/coding/problems?" + params.toString());
    const data = res.data;
    totalPages = Math.max(1, data.totalPages || 1);
    allLoadedProblems = data.items || [];

    document.getElementById("stat-total").textContent = data.totalElements || allLoadedProblems.length;

    let items = allLoadedProblems;
    if (statusFilter === "SOLVED") {
      items = items.filter((p) => p.solved);
    } else if (statusFilter === "UNSOLVED") {
      items = items.filter((p) => !p.solved);
    }

    list.innerHTML = "";
    if (items.length === 0) {
      list.innerHTML = `
        <div class="state-box">
          <p style="color: var(--muted); font-size: 14px;">No problems match your current search/filters.</p>
          <button class="nav-btn" style="margin-top: 10px;" onclick="document.getElementById('reset-filter-btn').click()">Reset Filters</button>
        </div>`;
    } else {
      items.forEach((p) => {
        const card = document.createElement("div");
        card.className = "problem-card-item";
        card.innerHTML = `
          <div class="p-left-info">
            <div class="p-status-icon ${p.solved ? "solved" : "unsolved"}">
              ${p.solved ? "✔" : "○"}
            </div>
            <div>
              <a href="/problem.html?id=${p.id}" class="p-card-title">${escapeHtml(p.title)}</a>
              <div class="p-card-sub">
                <span class="p-topic-chip">${p.topic.replace(/_/g, " ")}</span>
                <span>Slug: <code>${p.slug}</code></span>
              </div>
            </div>
          </div>
          <div class="p-right-actions">
            <span class="xp-chip">+${p.xpReward} XP</span>
            <span class="badge ${p.difficulty.toLowerCase()}">${p.difficulty}</span>
            <a href="/problem.html?id=${p.id}" class="nav-btn primary-btn" style="padding: 6px 14px; font-weight: 500;">
              ${p.solved ? "Solve Again" : "Solve Challenge"}
            </a>
          </div>`;
        list.appendChild(card);
      });
    }

    document.getElementById("page-info").textContent = `Page ${data.page} of ${totalPages} (${data.totalElements} Total Problems)`;
    document.getElementById("pagination").classList.toggle("hidden", totalPages <= 1);
    document.getElementById("prev-page").disabled = data.page <= 1;
    document.getElementById("next-page").disabled = data.page >= totalPages;
  } catch (err) {
    list.innerHTML = `<div class="state-box"><p style="color: var(--red);">${escapeHtml(err.message)}</p></div>`;
  }
}

async function loadRecommendations() {
  const container = document.getElementById("recommendations-list");
  container.innerHTML = '<div class="state-box"><div class="spinner"></div><p>Generating personalized recommendations...</p></div>';

  try {
    const res = await api.get("/api/coding/recommendations");
    const items = res.data || [];
    container.innerHTML = "";

    if (items.length === 0) {
      container.innerHTML = `<p class="muted" style="padding: 16px;">You have mastered all currently recommended challenges! Check out the Problem Browser.</p>`;
      return;
    }

    items.forEach((r) => {
      const card = document.createElement("div");
      card.className = "rec-card";
      card.innerHTML = `
        <div style="display:flex; justify-content:space-between; align-items:flex-start; margin-bottom:8px;">
          <h4 style="color:var(--text); font-size:16px;">${escapeHtml(r.title)}</h4>
          <span class="badge ${r.difficulty.toLowerCase()}">${r.difficulty}</span>
        </div>
        <p class="muted" style="font-size:13px; margin-bottom:12px; line-height:1.4;">${escapeHtml(r.reason)}</p>
        <div style="display:flex; justify-content:space-between; align-items:center;">
          <span class="badge" style="background:var(--chip-bg); font-size:11px;">Topic: ${r.topic.replace(/_/g, " ")}</span>
          <a href="/problem.html?id=${r.problemId}" class="nav-btn primary-btn" style="font-size:12px;">Start Problem &rarr;</a>
        </div>
      `;
      container.appendChild(card);
    });
  } catch (err) {
    container.innerHTML = `<p style="color:var(--red); padding:16px;">Failed to load recommendations: ${escapeHtml(err.message)}</p>`;
  }
}

async function loadProgress() {
  const stats = document.getElementById("progress-stats");
  const topicProg = document.getElementById("topic-progress");
  const calendar = document.getElementById("activity-calendar");

  stats.innerHTML = '<div class="spinner"></div>';
  topicProg.innerHTML = "";
  calendar.innerHTML = "";

  try {
    const res = await api.get("/api/coding/progress");
    const p = res.data;

    stats.innerHTML = `
      <div class="stat-card">
        <div class="stat-num">${p.problemsSolved}</div>
        <div class="stat-label">Problems Solved</div>
      </div>
      <div class="stat-card">
        <div class="stat-num">${p.problemsAttempted}</div>
        <div class="stat-label">Problems Attempted</div>
      </div>
      <div class="stat-card">
        <div class="stat-num">${p.streakDays} 🔥</div>
        <div class="stat-label">Current Streak</div>
      </div>
      <div class="stat-card">
        <div class="stat-num">${p.totalXp}</div>
        <div class="stat-label">Total Coding XP</div>
      </div>`;

    topicProg.innerHTML = (p.topicBreakdown || []).map((t) => {
      const pct = t.totalInTopic > 0 ? Math.round((t.solved / t.totalInTopic) * 100) : 0;
      return `
        <div class="topic-bar-item">
          <div class="topic-bar-head">
            <span style="font-weight: 500;">${t.topic.replace(/_/g, " ")}</span>
            <span class="muted" style="font-size: 12px;">${t.solved} / ${t.totalInTopic} solved (${pct}%)</span>
          </div>
          <div class="progress-bar-bg">
            <div class="progress-bar-fill" style="width: ${pct}%;"></div>
          </div>
        </div>`;
    }).join("");

    calendar.innerHTML = (p.recentActivityDays || []).map((d) => `
      <div class="calendar-cell ${d.solvedCount > 0 ? "active" : ""}" title="${d.date}: ${d.solvedCount} solved"></div>
    `).join("");
  } catch (err) {
    stats.innerHTML = `<p style="color:var(--red);">${escapeHtml(err.message)}</p>`;
  }
}

async function loadGlobalSubmissions() {
  const body = document.getElementById("global-submissions-body");
  body.innerHTML = '<tr><td colspan="8" style="color: var(--muted); text-align: center; padding: 16px;">Loading recent submissions...</td></tr>';

  try {
    const res = await api.get("/api/coding/submissions?page=1&size=20");
    const items = res.data.items || [];
    if (items.length === 0) {
      body.innerHTML = '<tr><td colspan="8" style="color: var(--muted); text-align: center; padding: 16px;">No submissions found. Start solving challenges in the Problem Browser!</td></tr>';
      return;
    }
    body.innerHTML = items.map((s) => {
      const ok = s.status === "ACCEPTED";
      const mid = s.status === "SOLVED" || s.status === "ATTEMPTED";
      return `
        <tr>
          <td>#${s.id}</td>
          <td style="font-weight: 500;"><a href="/problem.html?id=${s.problemId}" style="color: var(--accent); text-decoration: none;">Problem #${s.problemId}</a></td>
          <td>Java</td>
          <td><span class="status-chip ${ok ? "ok" : mid ? "mid" : "bad"}">${s.status.replace(/_/g, " ")}</span></td>
          <td>${s.testCasesPassed ?? "-"}/${s.testCasesTotal ?? "-"}</td>
          <td>${s.executionTimeMs != null ? s.executionTimeMs + "ms" : "-"}</td>
          <td>${s.score ?? "-"}%</td>
          <td>${new Date(s.createdAt).toLocaleDateString()}</td>
        </tr>`;
    }).join("");
  } catch (err) {
    body.innerHTML = `<tr><td colspan="8" style="color: var(--red);">${escapeHtml(err.message)}</td></tr>`;
  }
}

async function loadLeaderboard() {
  const body = document.getElementById("leaderboard-body");
  const mine = document.getElementById("leaderboard-mine");
  body.innerHTML = '<tr><td colspan="5" style="color: var(--muted); text-align: center;">Loading leaderboard...</td></tr>';

  try {
    const res = await api.get("/api/coding/leaderboard");
    const d = res.data;
    const items = d.topUsers || [];
    body.innerHTML = items.map((u, i) => `
      <tr class="${u.isCurrent ? "current-user-row" : ""}">
        <td style="font-weight: 600;">#${u.rank || i + 1}</td>
        <td>${escapeHtml(u.name)} ${u.isCurrent ? '<span class="badge" style="background:var(--accent); color:#000; font-size:10px;">YOU</span>' : ""}</td>
        <td>${u.problemsSolved}</td>
        <td>${u.xp} XP</td>
        <td>Level ${u.level}</td>
      </tr>`).join("");

    if (d.myRank) {
      mine.textContent = `Your current standing: Rank #${d.myRank} with ${d.mySolved} solved and ${d.myXp} XP.`;
    }
  } catch (err) {
    body.innerHTML = `<tr><td colspan="5" style="color: var(--red);">${escapeHtml(err.message)}</td></tr>`;
  }
}

function escapeHtml(s) {
  return String(s ?? "").replace(/[&<>"']/g, (c) => ({
    "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;",
  }[c]));
}
