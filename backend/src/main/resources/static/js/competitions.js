if (!auth.requireAuthentication()) {
  // redirected to login
} else {
  initCompetitions();
}

let activeTab = "discover";
let selectedCompetitionId = null;
let selectedProblemId = null;
let selectedSuggestedTasks = [];

function initCompetitions() {
  document.getElementById("logout-btn").addEventListener("click", () => auth.logout());
  document.getElementById("filter-competitions").addEventListener("click", loadCompetitions);
  document.getElementById("clear-competitions").addEventListener("click", () => {
    document.getElementById("competition-search").value = "";
    document.getElementById("competition-type").value = "";
    loadCompetitions();
  });
  document.querySelectorAll(".tab-btn").forEach((button) => {
    button.addEventListener("click", () => {
      document.querySelectorAll(".tab-btn").forEach((b) => b.classList.remove("active"));
      button.classList.add("active");
      activeTab = button.dataset.tab;
      selectedCompetitionId = null;
      selectedProblemId = null;
      document.getElementById("competition-detail").classList.add("hidden");
      loadCompetitions();
    });
  });
  const params = new URLSearchParams(window.location.search);
  if (params.get("id")) {
    selectedCompetitionId = params.get("id");
    loadDetail(selectedCompetitionId);
  }
  loadCompetitions();
}

async function loadCompetitions() {
  const list = document.getElementById("competition-list");
  list.innerHTML = '<div class="state-box"><div class="spinner"></div><p>Loading competitions...</p></div>';
  const params = new URLSearchParams();
  const search = document.getElementById("competition-search").value.trim();
  const type = document.getElementById("competition-type").value;
  let url = "/api/competitions";
  if (activeTab !== "discover") {
    url = "/api/competitions/mine";
    params.set("bucket", activeTab);
  }
  if (search) params.set("q", search);
  if (type) params.set("type", type);
  try {
    const res = await api.get(`${url}${params.toString() ? `?${params}` : ""}`);
    const competitions = res.data || [];
    if (!competitions.length) {
      list.innerHTML = '<div class="state-box"><p>No competitions found.</p></div>';
      return;
    }
    list.innerHTML = competitions.map(cardHtml).join("");
    bindListActions(list);
  } catch (err) {
    list.innerHTML = `<div class="state-box"><p>${escapeHtml(err.message)}</p></div>`;
  }
}

function cardHtml(item) {
  const team = [item.minTeamSize, item.maxTeamSize].filter((v) => v !== null && v !== undefined).join("-");
  const skills = (item.skills || []).slice(0, 5).map((skill) => `<span class="skill-chip">${escapeHtml(skill)}</span>`).join("");
  return `
    <article class="competition-card" data-id="${item.id}">
      <div class="competition-head">
        <a class="competition-title" href="/competitions.html?id=${item.id}">${escapeHtml(item.title)}</a>
        <span class="source-pill source-${String(item.dataSource || "database").toLowerCase()}">${escapeHtml(item.dataSource || "DATABASE")}</span>
      </div>
      <div class="competition-meta">${escapeHtml(label(item.eventType))} · ${escapeHtml(item.organizer || "Organizer not listed")} · ${escapeHtml(item.mode || "UNKNOWN")}</div>
      <div class="competition-facts">
        ${item.registrationDeadline ? `Registration: ${formatDate(item.registrationDeadline)}<br />` : ""}
        ${item.submissionDeadline ? `Submission: ${formatDate(item.submissionDeadline)}${item.daysToSubmission !== null ? ` · ${item.daysToSubmission}d` : ""}<br />` : ""}
        ${item.eligibility ? `Eligibility: ${escapeHtml(item.eligibility)}<br />` : ""}
        ${team ? `Team size: ${escapeHtml(team)}` : ""}
      </div>
      <div class="chip-row">
        <span class="deadline-pill deadline-${String(item.deadlineState || "upcoming").toLowerCase()}">${escapeHtml(item.deadlineState || "UPCOMING")}</span>
        ${item.participationStatus ? `<span class="status-pill">${escapeHtml(item.participationStatus)}</span>` : ""}
      </div>
      ${skills ? `<div class="chip-row">${skills}</div>` : ""}
      <div class="competition-actions">
        <button class="nav-btn" data-action="view">View</button>
        <button class="nav-btn" data-action="save">${item.saved ? "Saved" : "Save"}</button>
        <button class="nav-btn primary-btn" data-action="join">Join</button>
        <button class="nav-btn" data-action="team">Create Team</button>
      </div>
    </article>`;
}

function bindListActions(root) {
  root.querySelectorAll("[data-action]").forEach((button) => {
    button.addEventListener("click", async () => {
      const id = button.closest("[data-id]").dataset.id;
      const action = button.dataset.action;
      if (action === "view") return loadDetail(id);
      try {
        if (action === "save") await api.post(`/api/competitions/${id}/save`, {});
        if (action === "join") await api.post(`/api/competitions/${id}/join`, {});
        if (action === "team") {
          const name = prompt("Team name");
          if (!name) return;
          await api.post(`/api/competitions/${id}/teams`, { name });
        }
        showToast("Competition updated");
        await loadCompetitions();
        await loadDetail(id);
      } catch (err) {
        showToast(err.message);
      }
    });
  });
}

async function loadDetail(id) {
  selectedCompetitionId = id;
  const detail = document.getElementById("competition-detail");
  detail.classList.remove("hidden");
  detail.innerHTML = '<div class="state-box"><div class="spinner"></div><p>Loading command center...</p></div>';
  try {
    const res = await api.get(`/api/competitions/${id}`);
    renderDetail(res.data);
    window.history.replaceState({}, "", `/competitions.html?id=${id}`);
  } catch (err) {
    detail.innerHTML = `<div class="state-box"><p>${escapeHtml(err.message)}</p></div>`;
  }
}

function renderDetail(data) {
  const event = data.event;
  selectedProblemId = (data.problems || []).find((p) => p.selected)?.id || null;
  selectedSuggestedTasks = defaultSuggestedTasks(data);
  document.getElementById("competition-detail").innerHTML = `
    <div class="detail-main">
      ${section("Overview", overviewHtml(data))}
      ${data.problems?.length ? section("Problem Statements", problemsHtml(data.problems)) : ""}
      ${section("AI Preparation", aiHtml())}
      ${section("Ideas and MVP", ideasHtml())}
      ${section("Presentation and README", prepHtml())}
    </div>
    <aside class="detail-side">
      ${section("Readiness", readinessHtml(data.readiness))}
      ${section("Team", teamHtml(data))}
      ${section("Workspace", workspaceHtml(data))}
      ${section("Submission", submissionHtml(data))}
    </aside>`;
  bindDetailActions(data);
  loadIdeas(event.id);
}

function overviewHtml(data) {
  const event = data.event;
  const facts = [
    ["Organizer", event.organizer],
    ["Type", label(event.eventType)],
    ["Source", event.dataSource],
    ["Mode", event.mode],
    ["Location", event.location],
    ["Registration", formatMaybeDate(event.registrationDeadline)],
    ["Submission", formatMaybeDate(event.submissionDeadline)],
    ["Team Size", [event.minTeamSize, event.maxTeamSize].filter((x) => x !== null && x !== undefined).join("-")],
  ].filter(([, value]) => value);
  return `
    <div class="competition-head">
      <h2 class="section-title">${escapeHtml(event.title)}</h2>
      <span class="source-pill source-${String(event.dataSource || "database").toLowerCase()}">${escapeHtml(event.dataSource || "DATABASE")}</span>
    </div>
    ${data.description ? `<p>${escapeHtml(data.description)}</p>` : ""}
    <div class="fact-table">${facts.map(([k, v]) => `<div class="fact"><small>${escapeHtml(k)}</small>${escapeHtml(v)}</div>`).join("")}</div>
    ${textBlock("Rules", data.rules)}
    ${textBlock("Eligibility", event.eligibility)}
    ${textBlock("Technology Requirements", data.technologyRequirements)}
    ${textBlock("Prizes", data.prizeInfo)}
    ${listBlock("Submission Requirements", data.submissionRequirements)}
    ${data.officialUrl ? `<a class="nav-btn" href="${escapeHtml(data.officialUrl)}" target="_blank" rel="noopener">Official Link</a>` : ""}
    <div class="competition-actions">
      <button class="nav-btn" data-detail-action="save">Save</button>
      <button class="nav-btn primary-btn" data-detail-action="join">Join</button>
      <button class="nav-btn" data-detail-action="leave">Leave</button>
    </div>`;
}

function problemsHtml(problems) {
  return `<div class="problem-list">${problems.map((p) => `
    <article class="problem-item">
      <div class="competition-head">
        <strong>${escapeHtml(p.title)}</strong>
        ${p.selected ? '<span class="status-pill">SELECTED</span>' : `<button class="nav-btn" data-problem-id="${p.id}">Select</button>`}
      </div>
      ${p.description ? `<p class="muted">${escapeHtml(p.description)}</p>` : ""}
      ${p.requirements?.length ? `<div class="chip-row">${p.requirements.map((x) => `<span class="skill-chip">${escapeHtml(x)}</span>`).join("")}</div>` : ""}
    </article>`).join("")}</div>`;
}

function readinessHtml(readiness) {
  if (!readiness) return '<p class="muted">Join this competition to calculate readiness.</p>';
  return `
    <div class="competition-head">
      <strong>${readiness.score}% ready</strong>
      <span class="status-pill">${escapeHtml(readiness.state)}</span>
    </div>
    <div class="readiness-meter"><div class="readiness-fill" style="width:${Math.max(0, Math.min(100, readiness.score))}%"></div></div>
    <div class="checklist">${(readiness.checklist || []).map((item) => `
      <div class="check-item ${item.complete ? "complete" : "pending"}">
        <strong>${item.complete ? "[x]" : "[ ]"} ${escapeHtml(item.label)}</strong>
        <div class="muted">${escapeHtml(item.source)}</div>
      </div>`).join("")}</div>`;
}

function teamHtml(data) {
  if (!data.team) {
    return `
      <form class="inline-form" id="team-form">
        <input name="name" required placeholder="Team name" />
        <button class="nav-btn primary-btn">Create</button>
      </form>`;
  }
  return `
    <strong>${escapeHtml(data.team.name)}</strong>
    <div class="team-list">${data.team.members.map((m) => `<div class="team-member">User #${m.userId} · ${escapeHtml(m.role)} · ${escapeHtml(m.status)}</div>`).join("")}</div>
    ${Object.keys(data.team.coverage || {}).length ? `<div class="fact-table">${Object.entries(data.team.coverage).map(([k, v]) => `<div class="fact"><small>${escapeHtml(k)}</small>${escapeHtml(v)}</div>`).join("")}</div>` : ""}
    ${(data.team.recommendations || []).map((x) => `<p class="muted">${escapeHtml(x)}</p>`).join("")}
    <form class="inline-form" id="invite-form">
      <input name="studentUserId" type="number" min="1" required placeholder="Student user ID" />
      <button class="nav-btn">Invite</button>
    </form>`;
}

function workspaceHtml(data) {
  return `
    ${data.projectId ? `<a class="nav-btn primary-btn" href="/project-workspace.html?id=${data.projectId}">Open workspace</a>` : `<button class="nav-btn primary-btn" data-detail-action="workspace">Create workspace</button>`}
    <button class="nav-btn" data-detail-action="accept-mvp">Accept MVP Tasks</button>
    <p class="muted">Tasks, milestones, requirements, GitHub, testing, deployment, README, and portfolio evidence stay in Project Workspace.</p>`;
}

function submissionHtml(data) {
  if (data.submission?.submittedAt) {
    return `<p>Submission already recorded.</p><p class="muted">${formatDateTime(data.submission.submittedAt)}</p>`;
  }
  return `
    <form class="stacked-form" id="submission-form">
      <input name="submissionUrl" placeholder="Submission URL (https)" />
      <input name="repositoryUrl" placeholder="Repository URL (https)" />
      <input name="demoUrl" placeholder="Demo URL (https)" />
      <input name="presentationUrl" placeholder="Presentation URL (https)" />
      <input name="videoUrl" placeholder="Video URL (https)" />
      <textarea name="notes" placeholder="Final review notes"></textarea>
      <label class="check-label"><input name="confirmed" type="checkbox" required /> Confirm submission for this competition</label>
      <button class="nav-btn primary-btn">Submit</button>
    </form>`;
}

function aiHtml() {
  return `
    <form class="stacked-form" id="ai-form">
      <select name="mode">
        <option value="COPILOT">Copilot</option>
        <option value="PROBLEM_ANALYZER">Problem Analyzer</option>
        <option value="DEMO_COACH">Demo Coach</option>
        <option value="PITCH">Pitch Generator</option>
        <option value="JUDGE_QUESTIONS">Judge Questions</option>
        <option value="ANSWER_COACH">Answer Coach</option>
      </select>
      <input name="durationMinutes" type="number" min="1" max="20" placeholder="Demo minutes" />
      <textarea name="question" placeholder="Ask about scope, demo, risks, README, architecture..."></textarea>
      <textarea name="answer" placeholder="Practice answer for Answer Coach"></textarea>
      <button class="nav-btn primary-btn">Ask AI</button>
    </form>
    <div id="ai-answer" class="ai-answer muted"></div>`;
}

function ideasHtml() {
  return '<div id="idea-list" class="idea-list"><p class="muted">Loading AI-generated preparation ideas...</p></div>';
}

function prepHtml() {
  return `
    <div class="fact-table">
      ${["Problem", "Existing Gap", "Solution", "Features", "Architecture", "Technology", "AI", "Demo", "Impact", "Future Scope"].map((x) => `<div class="fact"><small>Slide</small>${x}<br /><span class="muted">Needs Review</span></div>`).join("")}
    </div>
    <p class="muted">README sections should be saved in Project Workspace documentation after review: title, problem, solution, features, stack, architecture, installation, environment variables, API, database, testing, deployment, screenshots, and future scope.</p>`;
}

async function loadIdeas(id) {
  try {
    const params = selectedProblemId ? `?problemId=${selectedProblemId}` : "";
    const res = await api.get(`/api/competitions/${id}/ideas${params}`);
    document.getElementById("idea-list").innerHTML = (res.data.ideas || []).map((idea) => `
      <article class="idea-item">
        <strong>${escapeHtml(idea.title)}</strong>
        <p class="muted">${escapeHtml(idea.concept)}</p>
        <div class="chip-row">${Object.entries(idea.transparentScores || {}).map(([k, v]) => `<span class="status-pill">${escapeHtml(label(k))}: ${v}</span>`).join("")}</div>
      </article>`).join("");
  } catch (err) {
    document.getElementById("idea-list").innerHTML = `<p class="muted">${escapeHtml(err.message)}</p>`;
  }
}

function bindDetailActions(data) {
  document.querySelectorAll("[data-detail-action]").forEach((button) => {
    button.addEventListener("click", async () => {
      const action = button.dataset.detailAction;
      try {
        if (action === "save") await api.post(`/api/competitions/${data.event.id}/save`, {});
        if (action === "join") await api.post(`/api/competitions/${data.event.id}/join`, {});
        if (action === "leave") await api.post(`/api/competitions/${data.event.id}/leave`, {});
        if (action === "workspace") await api.post(`/api/competitions/${data.event.id}/workspace`, {});
        if (action === "accept-mvp") await api.post(`/api/competitions/${data.event.id}/mvp/tasks/accept`, { tasks: selectedSuggestedTasks });
        showToast("Command center updated");
        await loadCompetitions();
        await loadDetail(data.event.id);
      } catch (err) {
        showToast(err.message);
      }
    });
  });
  document.querySelectorAll("[data-problem-id]").forEach((button) => {
    button.addEventListener("click", async () => {
      try {
        await api.post(`/api/competitions/${data.event.id}/problems/${button.dataset.problemId}/select`, {});
        showToast("Problem selected");
        await loadDetail(data.event.id);
      } catch (err) {
        showToast(err.message);
      }
    });
  });
  document.getElementById("team-form")?.addEventListener("submit", async (event) => {
    event.preventDefault();
    try {
      const form = new FormData(event.target);
      await api.post(`/api/competitions/${data.event.id}/teams`, { name: form.get("name") });
      showToast("Team created");
      await loadDetail(data.event.id);
    } catch (err) {
      showToast(err.message);
    }
  });
  document.getElementById("invite-form")?.addEventListener("submit", async (event) => {
    event.preventDefault();
    try {
      const form = new FormData(event.target);
      await api.post(`/api/competitions/${data.event.id}/teams/${data.team.id}/invite`, { studentUserId: Number(form.get("studentUserId")) });
      showToast("Invitation sent");
    } catch (err) {
      showToast(err.message);
    }
  });
  document.getElementById("submission-form")?.addEventListener("submit", async (event) => {
    event.preventDefault();
    const form = new FormData(event.target);
    try {
      await api.post(`/api/competitions/${data.event.id}/submit`, {
        confirmed: form.get("confirmed") === "on",
        submissionUrl: value(form, "submissionUrl"),
        repositoryUrl: value(form, "repositoryUrl"),
        demoUrl: value(form, "demoUrl"),
        presentationUrl: value(form, "presentationUrl"),
        videoUrl: value(form, "videoUrl"),
        notes: value(form, "notes"),
      });
      showToast("Submission recorded");
      await loadDetail(data.event.id);
    } catch (err) {
      showToast(err.message);
    }
  });
  document.getElementById("ai-form")?.addEventListener("submit", async (event) => {
    event.preventDefault();
    const form = new FormData(event.target);
    const target = document.getElementById("ai-answer");
    target.textContent = "Thinking...";
    try {
      const res = await api.post(`/api/competitions/${data.event.id}/ai`, {
        mode: form.get("mode"),
        question: value(form, "question"),
        answer: value(form, "answer"),
        durationMinutes: form.get("durationMinutes") ? Number(form.get("durationMinutes")) : null,
      });
      target.textContent = `${res.data.aiUsed ? "AI" : "Fallback"} · ${res.data.mode}\n\n${res.data.answer}`;
      target.classList.remove("muted");
    } catch (err) {
      target.textContent = err.message;
    }
  });
}

function defaultSuggestedTasks(data) {
  const title = data.problems?.find((p) => p.selected)?.title || data.event.title;
  return [
    { title: "Confirm competition requirements", description: "Review stored rules, deadline, and submission checklist.", status: "TODO", priority: "HIGH", estimatedMinutes: 45 },
    { title: `Build MVP for ${title}`, description: "Implement one reliable demo path before expanding scope.", status: "TODO", priority: "CRITICAL", estimatedMinutes: 120 },
    { title: "Record test evidence", description: "Add actual test or manual QA records in Project Workspace.", status: "TODO", priority: "HIGH", estimatedMinutes: 60 },
    { title: "Prepare README and pitch", description: "Draft documentation and presentation from implemented features only.", status: "TODO", priority: "HIGH", estimatedMinutes: 75 },
  ];
}

function section(title, content) {
  if (!content) return "";
  return `<section class="detail-section"><h3 class="section-title">${escapeHtml(title)}</h3>${content}</section>`;
}

function textBlock(title, value) {
  return value ? `<div><strong>${escapeHtml(title)}</strong><p class="muted">${escapeHtml(value)}</p></div>` : "";
}

function listBlock(title, values) {
  return values?.length ? `<div><strong>${escapeHtml(title)}</strong><div class="chip-row">${values.map((x) => `<span class="skill-chip">${escapeHtml(x)}</span>`).join("")}</div></div>` : "";
}

function value(form, key) {
  const raw = form.get(key);
  return raw && String(raw).trim() ? String(raw).trim() : null;
}

function label(value) {
  return String(value || "").replaceAll("_", " ").replace(/([a-z])([A-Z])/g, "$1 $2").toLowerCase().replace(/\b\w/g, (c) => c.toUpperCase());
}

function formatMaybeDate(value) {
  return value ? formatDate(value) : null;
}

function formatDate(value) {
  try {
    return new Date(`${value}T00:00:00`).toLocaleDateString();
  } catch {
    return value;
  }
}

function formatDateTime(value) {
  try {
    return new Date(value).toLocaleString();
  } catch {
    return value;
  }
}

function showToast(message) {
  const toast = document.getElementById("toast");
  toast.textContent = message;
  toast.classList.remove("hidden");
  setTimeout(() => toast.classList.add("hidden"), 3000);
}

function escapeHtml(value) {
  return String(value ?? "").replace(/[&<>"']/g, (char) => ({
    "&": "&amp;",
    "<": "&lt;",
    ">": "&gt;",
    '"': "&quot;",
    "'": "&#039;",
  }[char]));
}
