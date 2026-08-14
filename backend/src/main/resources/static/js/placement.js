if (!auth.requireAuthentication()) {
  // redirected to login
} else {
  initPlacement();
}

const ACTION_LINKS = {
  IMPROVE_RESUME: "/resume.html",
  PRACTICE_CODING: "/coding.html",
  START_INTERVIEW: "/interview.html",
  OPEN_ROADMAP: "/roadmap.html",
  ASK_AI_MENTOR: "/ai-mentor.html",
  VIEW_COMPANIES: null,
};

(async () => {
  try {
    const user = await auth.getCurrentUser();
    if (user && user.role === "ADMIN") {
      const adminLink = document.getElementById("admin-link");
      if (adminLink) adminLink.classList.remove("hidden");
    }
  } catch {
    // Non-fatal: admin link simply stays hidden.
  }
})();

let currentPage = 1;
let totalPages = 1;
let companyPage = 1;
let companyTotalPages = 1;
let expandedApplication = null;

function initPlacement() {
  document.getElementById("logout-btn").addEventListener("click", () => auth.logout());

  document.getElementById("tab-command").addEventListener("click", () => switchTab("command"));
  document.getElementById("tab-drives").addEventListener("click", () => switchTab("drives"));
  document.getElementById("tab-applications").addEventListener("click", () => switchTab("applications"));
  document.getElementById("tab-companies").addEventListener("click", () => switchTab("companies"));
  document.getElementById("tab-notifications").addEventListener("click", () => switchTab("notifications"));

  document.getElementById("apply-filter-btn").addEventListener("click", () => {
    currentPage = 1;
    loadDrives();
  });
  document.getElementById("prev-page").addEventListener("click", () => {
    if (currentPage > 1) { currentPage--; loadDrives(); }
  });
  document.getElementById("next-page").addEventListener("click", () => {
    if (currentPage < totalPages) { currentPage++; loadDrives(); }
  });
  document.getElementById("company-filter-btn").addEventListener("click", () => {
    companyPage = 1;
    loadCompanies();
  });
  document.getElementById("mark-read-btn").addEventListener("click", markAllRead);

  loadRecommendation();
  loadCommandCenter();
}

function switchTab(tab) {
  const tabs = {
    command: "tab-command",
    drives: "tab-drives", applications: "tab-applications",
    companies: "tab-companies", notifications: "tab-notifications",
  };
  const views = {
    command: "view-command",
    drives: "view-drives", applications: "view-applications",
    companies: "view-companies", notifications: "view-notifications",
  };
  for (const [key, btnId] of Object.entries(tabs)) {
    document.getElementById(btnId).classList.toggle("active", key === tab);
    document.getElementById(views[key]).classList.toggle("hidden", key !== tab);
  }
  if (tab === "command") loadCommandCenter();
  if (tab === "applications") loadApplications();
  if (tab === "companies") loadCompanies();
  if (tab === "notifications") loadNotifications();
}

async function loadCommandCenter() {
  const root = document.getElementById("command-center");
  root.innerHTML = '<div class="state-box"><div class="spinner"></div><p>Loading interview command center...</p></div>';
  try {
    const res = await api.get("/api/interview-command-center");
    renderCommandCenter(res.data);
  } catch (err) {
    root.innerHTML = `<div class="state-box"><p>${escapeHtml(err.message)}</p></div>`;
  }
}

function renderCommandCenter(data) {
  const root = document.getElementById("command-center");
  const readiness = data.readiness || {};
  const setup = data.setup || {};
  root.innerHTML = `
    <div class="command-grid">
      <section class="card command-panel">
        <div class="panel-head">
          <div>
            <h3>Placement Readiness</h3>
            <p class="muted">${escapeHtml(readiness.state || "NOT_READY")} &middot; ${readiness.overall ?? "—"}%</p>
          </div>
          <a class="nav-btn" href="/career-copilot.html">Career Copilot</a>
        </div>
        <div class="readiness-bar"><span style="width:${Math.max(0, Math.min(100, readiness.overall || 0))}%"></span></div>
        <div class="dimension-grid">${(readiness.dimensions || []).map(dimensionHtml).join("")}</div>
      </section>
      <section class="card command-panel">
        <h3>Start Interview</h3>
        <form class="command-form" id="command-start-form">
          <select name="interviewType">${(setup.enabledTypes || ["TECHNICAL", "HR", "BEHAVIORAL", "CODING", "PROJECT", "MIXED"]).map((type) => `<option value="${type}">${label(type)}</option>`).join("")}</select>
          <input name="targetRole" maxlength="200" value="${escapeAttr(setup.targetRole || "")}" placeholder="Target role" />
          <select name="difficulty">${["BEGINNER", "INTERMEDIATE", "ADVANCED"].map((d) => `<option value="${d}" ${d === setup.difficulty ? "selected" : ""}>${label(d)}</option>`).join("")}</select>
          <input name="numberOfQuestions" type="number" min="5" max="20" value="${setup.recommendedQuestions || 8}" />
          <input name="timeLimitMinutes" type="number" min="5" max="120" value="${setup.timeLimitMinutes || 30}" />
          <button class="nav-btn primary-action">Start</button>
        </form>
      </section>
      <section class="card command-panel">
        <h3>AI Interview Coach</h3>
        <form class="command-form" id="coach-form">
          <select name="mode">
            <option value="READINESS">How ready am I?</option>
            <option value="STUDY_PLAN">What should I study?</option>
            <option value="LOW_SCORE">Why did I score low?</option>
            <option value="ROLE_MOCK">Give me a role interview</option>
          </select>
          <textarea name="question" placeholder="Ask about readiness, weak areas, company prep, HR, DSA, projects..."></textarea>
          <button class="nav-btn">Ask</button>
        </form>
        <div id="coach-answer" class="coach-answer muted"></div>
      </section>
    </div>
    <div class="command-grid lower">
      ${commandSection("Upcoming Interviews", upcomingHtml(data.upcomingInterviews || []))}
      ${commandSection("Interview Performance", performanceHtml(data))}
      ${commandSection("Skill Gaps", gapsHtml(data.weakAreas || []))}
      ${commandSection("Recommended Actions", actionsHtml(data.recommendedActions || []))}
      ${commandSection("Coding Practice", codingHtml(data.codingPractice || []))}
      ${commandSection("Placement Progress", progressHtml(data.placementProgress || {}))}
    </div>`;
  bindCommandActions(data);
}

function dimensionHtml(d) {
  return `<div class="dimension-card"><small>${escapeHtml(d.name)}</small><strong>${d.score === null || d.score === undefined ? "—" : d.score + "%"}</strong><span>${escapeHtml(d.state)}</span></div>`;
}

function upcomingHtml(items) {
  if (!items.length) return '<p class="muted">No upcoming placement interview rounds are scheduled.</p>';
  return items.map((item) => `<div class="command-row">
    <div><strong>${escapeHtml(item.company)} &middot; ${escapeHtml(item.role)}</strong><br /><span class="muted">${formatDate(item.scheduledAt)} &middot; ${escapeHtml(item.stage)}</span></div>
    <span class="badge ${escapeHtml(item.preparationStatus)}">${escapeHtml(item.preparationStatus)}</span>
    <button class="nav-btn" data-plan-app="${item.applicationId}">Plan</button>
    <button class="nav-btn" data-company-mock="${item.applicationId}">Mock</button>
  </div>`).join("");
}

function performanceHtml(data) {
  const trend = data.trend || {};
  const history = data.history || [];
  const improvement = trend.improvement === null || trend.improvement === undefined ? "—" : `${trend.improvement >= 0 ? "+" : ""}${trend.improvement}`;
  return `<div class="fact-row"><span>Previous</span><strong>${trend.previous ?? "—"}</strong></div>
    <div class="fact-row"><span>Current</span><strong>${trend.current ?? "—"}</strong></div>
    <div class="fact-row"><span>Improvement</span><strong>${improvement}</strong></div>
    <div class="history-list">${history.slice(0, 5).map((h) => `<div class="command-row"><span>${escapeHtml(h.type)} &middot; ${escapeHtml(h.role)}</span><strong>${h.score}%</strong></div>`).join("")}</div>`;
}

function gapsHtml(items) {
  return items.length ? `<div class="skill-chips">${items.map((item) => `<span>${escapeHtml(item)}</span>`).join("")}</div>` : '<p class="muted">No weak areas detected from evaluated sessions yet.</p>';
}

function actionsHtml(items) {
  return items.map((item) => `<div class="command-row"><div><strong>${escapeHtml(item.title)}</strong><br /><span class="muted">${escapeHtml(item.reason)}</span></div><a class="nav-btn" href="${escapeHtml(item.actionUrl)}">Open</a></div>`).join("");
}

function codingHtml(items) {
  return items.length ? items.map((item) => `<div class="command-row"><div><strong>${escapeHtml(item.title)}</strong><br /><span class="muted">${escapeHtml(item.topic)} &middot; ${escapeHtml(item.difficulty)}</span></div><a class="nav-btn" href="${escapeHtml(item.actionUrl)}">Practice</a></div>`).join("") : '<p class="muted">No active coding problems are available.</p>';
}

function progressHtml(progress) {
  return ["saved", "applied", "shortlisted", "assessment", "interview", "selected", "rejected", "withdrawn"]
    .map((key) => `<div class="fact-row"><span>${label(key)}</span><strong>${progress[key] ?? 0}</strong></div>`)
    .join("") + `<p class="muted">Current stage: ${escapeHtml(progress.currentStage || "SAVED")}</p>`;
}

function commandSection(title, content) {
  return `<section class="card command-panel"><h3>${escapeHtml(title)}</h3>${content}</section>`;
}

function bindCommandActions(data) {
  document.getElementById("command-start-form")?.addEventListener("submit", async (event) => {
    event.preventDefault();
    const form = new FormData(event.target);
    try {
      const res = await api.post("/api/interview-command-center/start", {
        interviewType: form.get("interviewType"),
        targetRole: value(form, "targetRole"),
        difficulty: form.get("difficulty"),
        numberOfQuestions: Number(form.get("numberOfQuestions")),
        timeLimitMinutes: Number(form.get("timeLimitMinutes")),
        mode: "MOCK",
      });
      window.location.href = res.data.actionUrl;
    } catch (err) {
      showToast("Interview failed", err.message);
    }
  });
  document.getElementById("coach-form")?.addEventListener("submit", async (event) => {
    event.preventDefault();
    const form = new FormData(event.target);
    const target = document.getElementById("coach-answer");
    target.textContent = "Thinking...";
    try {
      const res = await api.post("/api/interview-command-center/coach", { mode: form.get("mode"), question: value(form, "question") });
      target.textContent = `${res.data.aiUsed ? "AI" : "Fallback"}\n\n${res.data.answer}`;
      target.classList.remove("muted");
    } catch (err) {
      target.textContent = err.message;
    }
  });
  document.querySelectorAll("[data-plan-app]").forEach((button) => {
    button.addEventListener("click", async () => {
      try {
        const res = await api.get(`/api/interview-command-center/preparation-plan?applicationId=${button.dataset.planApp}`);
        showToast("Preparation plan", [...res.data.today, ...res.data.tomorrow, ...res.data.beforeInterview].join(" · "));
      } catch (err) {
        showToast("Plan failed", err.message);
      }
    });
  });
  document.querySelectorAll("[data-company-mock]").forEach((button) => {
    button.addEventListener("click", async () => {
      try {
        const app = (data.applications || []).find((item) => String(item.id) === String(button.dataset.companyMock));
        const res = await api.post("/api/interview-command-center/start", {
          interviewType: "MIXED",
          targetRole: app?.role || data.setup?.targetRole,
          applicationId: Number(button.dataset.companyMock),
          difficulty: data.setup?.difficulty || "INTERMEDIATE",
          numberOfQuestions: 8,
          mode: "MOCK",
        });
        window.location.href = res.data.actionUrl;
      } catch (err) {
        showToast("Mock failed", err.message);
      }
    });
  });
}

// ------------------------------------------------------------------
// Recommendation
// ------------------------------------------------------------------

async function loadRecommendation() {
  const card = document.getElementById("recommendation-card");
  try {
    const res = await api.get("/api/placement/recommendations");
    const r = res.data;
    const links = (r.actions || [])
      .map((a) => {
        const href = ACTION_LINKS[a];
        if (href) return `<a class="nav-btn" href="${href}">${a.replace(/_/g, " ")}</a>`;
        return `<button class="nav-btn" data-action="${a}">${a.replace(/_/g, " ")}</button>`;
      })
      .join("");
    card.innerHTML = `
      <div class="rec-focus">Focus: ${escapeHtml(r.focus)}</div>
      <div class="rec-title">${escapeHtml(r.title)}</div>
      <div class="rec-desc">${escapeHtml(r.description)}</div>
      <div class="rec-actions">${links}</div>`;
    card.querySelectorAll("[data-action]").forEach((btn) => {
      btn.addEventListener("click", () => switchTab("companies"));
    });
  } catch (err) {
    card.innerHTML = `<div class="state-box"><p>${escapeHtml(err.message)}</p></div>`;
  }
}

// ------------------------------------------------------------------
// Drives
// ------------------------------------------------------------------

async function loadDrives() {
  const list = document.getElementById("drives-list");
  list.innerHTML = '<div class="state-box"><div class="spinner"></div><p>Loading drives...</p></div>';
  const company = document.getElementById("search-company").value.trim();
  const role = document.getElementById("search-role").value.trim();
  const location = document.getElementById("search-location").value.trim();
  const status = document.getElementById("status-select").value;
  const eligibleOnly = document.getElementById("eligible-only").checked;
  const params = new URLSearchParams({ page: currentPage, size: 10 });
  if (company) params.set("company", company);
  if (role) params.set("role", role);
  if (location) params.set("location", location);
  if (status) params.set("status", status);
  if (eligibleOnly) params.set("eligibleOnly", "true");

  try {
    const res = await api.get("/api/placement/drives?" + params.toString());
    const data = res.data;
    totalPages = Math.max(1, data.totalPages || 1);
    list.innerHTML = "";

    if (!data.content || data.content.length === 0) {
      list.innerHTML = '<div class="state-box"><p>No drives match your filters.</p></div>';
    } else {
      data.content.forEach((d) => {
        const row = document.createElement("div");
        row.className = "drive-row";
        const eligBadge = `<span class="badge ${d.eligibilityStatus}">${d.eligibilityStatus || "N/A"}</span>`;
        const applyBtn = d.applied
          ? `<span class="applied-mark">&#10003; Applied</span>`
          : (d.status === "OPEN"
              ? `<button class="nav-btn" data-apply="${d.id}">Apply</button>`
              : `<span class="badge CLOSED">Closed</span>`);
        row.innerHTML = `
          <div>
            <div class="d-title">${escapeHtml(d.title)}</div>
            <div class="d-meta">
              ${escapeHtml(d.companyName)} &middot; ${escapeHtml(d.role)} &middot; ${escapeHtml(d.location || "Remote/On-site")}
              <br />Deadline: ${d.applicationDeadline ? escapeHtml(d.applicationDeadline) : "Not set"}
              ${d.salaryMin ? `<br />CTC: ${d.salaryMin}${d.salaryMax ? " - " + d.salaryMax : ""}` : ""}
            </div>
          </div>
          <div class="d-right">
            ${eligBadge}
            <span class="badge ${d.status}">${d.status}</span>
            <button class="nav-btn" data-detail="${d.id}">Details</button>
            ${applyBtn}
          </div>`;
        const detail = document.createElement("div");
        detail.className = "card hidden";
        detail.id = "drive-detail-" + d.id;
        detail.dataset.driveId = d.id;
        row.after(detail);
        row.querySelector("[data-detail]").addEventListener("click", () => toggleDriveDetail(d.id));
        const apply = row.querySelector("[data-apply]");
        if (apply) apply.addEventListener("click", () => applyToDrive(d.id));
        list.appendChild(row);
        list.appendChild(detail);
      });
    }

    document.getElementById("page-info").textContent = `Page ${data.page ?? currentPage} of ${totalPages} (${data.totalElements ?? 0} drives)`;
    document.getElementById("pagination").classList.toggle("hidden", totalPages <= 1);
    document.getElementById("prev-page").disabled = (data.page ?? currentPage) <= 1;
    document.getElementById("next-page").disabled = (data.page ?? currentPage) >= totalPages;
  } catch (err) {
    list.innerHTML = `<div class="state-box"><p>${escapeHtml(err.message)}</p></div>`;
  }
}

async function toggleDriveDetail(driveId) {
  const detail = document.getElementById("drive-detail-" + driveId);
  if (!detail.classList.contains("hidden")) {
    detail.classList.add("hidden");
    return;
  }
  detail.classList.remove("hidden");
  detail.innerHTML = '<div class="state-box"><div class="spinner"></div></div>';
  try {
    const [driveRes, eligRes] = await Promise.all([
      api.get("/api/placement/drives/" + driveId),
      api.get("/api/placement/drives/" + driveId + "/eligibility"),
    ]);
    const d = driveRes.data;
    const elig = eligRes.data;
    const checks = (elig.requirements || [])
      .map((c) => `<li class="${c.passed ? "" : "tl-status"}">${escapeHtml(c.name)}: required ${escapeHtml(c.required || "—")}${c.student ? " / you: " + escapeHtml(c.student) : ""} ${c.passed ? "&#10003;" : c.verified ? "&#10007;" : "unverified"}</li>`)
      .join("");
    const skills = (d.requiredSkills || []).map((s) => `<span>${escapeHtml(s)}</span>`).join("");
    detail.innerHTML = `
      <h3>${escapeHtml(d.title)}</h3>
      <p class="muted">${escapeHtml(d.companyName)}${d.industry ? " &middot; " + escapeHtml(d.industry) : ""}</p>
      <p style="margin-top:10px;font-size:13px;line-height:1.7;">${escapeHtml(d.description || "No description provided.")}</p>
      <div style="margin-top:12px;font-size:13px;" class="muted">
        Role: ${escapeHtml(d.role)}<br />
        Location: ${escapeHtml(d.location || "Not specified")}<br />
        Drive type: ${escapeHtml(d.driveType)}<br />
        Start: ${d.startDate || "TBD"} &middot; End: ${d.endDate || "TBD"}<br />
        Deadline: ${d.applicationDeadline || "Not set"}<br />
        ${d.salaryMin ? "CTC: " + d.salaryMin + (d.salaryMax ? " - " + d.salaryMax : "") : ""}
      </div>
      ${skills ? `<div style="margin-top:12px;"><div class="skill-chips">${skills}</div></div>` : ""}
      <div style="margin-top:12px;">
        <h4>Eligibility: <span class="badge ${elig.status}">${elig.status}</span></h4>
        <ul class="timeline">${checks}</ul>
      </div>`;
  } catch (err) {
    detail.innerHTML = `<div class="state-box"><p>${escapeHtml(err.message)}</p></div>`;
  }
}

async function applyToDrive(driveId) {
  try {
    await api.post(`/api/placement/drives/${driveId}/apply`);
    showToast("Applied", "Your application has been submitted.");
    currentPage = 1;
    loadDrives();
  } catch (err) {
    showToast("Application failed", err.message);
  }
}

// ------------------------------------------------------------------
// Applications
// ------------------------------------------------------------------

async function loadApplications() {
  const list = document.getElementById("applications-list");
  const detail = document.getElementById("application-detail");
  detail.classList.add("hidden");
  detail.innerHTML = "";
  list.innerHTML = '<div class="state-box"><div class="spinner"></div><p>Loading applications...</p></div>';
  try {
    const res = await api.get("/api/placement/applications");
    const apps = res.data || [];
    list.innerHTML = "";
    if (apps.length === 0) {
      list.innerHTML = '<div class="state-box"><p>You have not applied to any drives yet.</p></div>';
      return;
    }
    apps.forEach((a) => {
      const row = document.createElement("div");
      row.className = "app-row";
      row.innerHTML = `
        <div>
          <div class="d-title">${escapeHtml(a.companyName)} - ${escapeHtml(a.role)}</div>
          <div class="d-meta">${escapeHtml(a.driveTitle)} &middot; Next step: ${escapeHtml(a.nextStep)}</div>
        </div>
        <div class="d-right">
          <span class="a-status">${escapeHtml(a.status)}</span>
          <button class="nav-btn" data-app-detail="${a.id}">Track</button>
          ${(a.status === "APPLIED" || a.status === "SHORTLISTED")
            ? `<button class="nav-btn" data-withdraw="${a.id}">Withdraw</button>` : ""}
        </div>`;
      row.querySelector("[data-app-detail]").addEventListener("click", () => showApplicationDetail(a.id));
      const withdraw = row.querySelector("[data-withdraw]");
      if (withdraw) withdraw.addEventListener("click", () => withdrawApplication(a.id));
      list.appendChild(row);
    });
  } catch (err) {
    list.innerHTML = `<div class="state-box"><p>${escapeHtml(err.message)}</p></div>`;
  }
}

async function showApplicationDetail(applicationId) {
  const list = document.getElementById("applications-list");
  const detail = document.getElementById("application-detail");
  try {
    const res = await api.get("/api/placement/applications/" + applicationId);
    const a = res.data;
    const timeline = (a.timeline || []).map((t) => `
      <li>
        <span class="tl-status">${escapeHtml(t.oldStatus)} &rarr; ${escapeHtml(t.newStatus)}</span>
        <br /><span>${formatDate(t.changedAt)}</span>
        ${t.notes ? "<br /><span>" + escapeHtml(t.notes) + "</span>" : ""}
      </li>`).join("");
    const rounds = (a.interviewRounds || []).map((r) => `
      <div class="round-card">
        <strong>Round ${r.roundNumber}: ${escapeHtml(r.roundType)}</strong>
        &middot; ${escapeHtml(r.status)}
        ${r.scheduledAt ? "<br />Scheduled: " + formatDate(r.scheduledAt) : ""}
        ${r.result ? "<br />Result: " + escapeHtml(r.result) : ""}
        ${r.feedback ? "<br />Feedback: " + escapeHtml(r.feedback) : ""}
      </div>`).join("");
    const offer = a.offer ? `
      <div class="offer-box">
        <strong>Offer: ${escapeHtml(a.offer.role)}</strong> &middot; Status: ${escapeHtml(a.offer.status)}
        ${a.offer.salary ? "<br />CTC: " + escapeHtml(a.offer.salary) : ""}
        ${a.offer.location ? "<br />Location: " + escapeHtml(a.offer.location) : ""}
        ${a.offer.joiningDate ? "<br />Joining: " + escapeHtml(a.offer.joiningDate) : ""}
      </div>` : "";
    detail.innerHTML = `
      <h3>${escapeHtml(a.companyName)} - ${escapeHtml(a.role)}</h3>
      <p class="muted">${escapeHtml(a.driveTitle)} &middot; ${escapeHtml(a.driveLocation || "On-site")} &middot; Status: <span class="a-status">${escapeHtml(a.status)}</span></p>
      <h4 style="margin-top:16px;">Timeline</h4>
      <ul class="timeline">${timeline}</ul>
      ${rounds ? `<h4>Interview rounds</h4><div class="rounds-grid">${rounds}</div>` : ""}
      ${offer}
      <button class="nav-btn" id="detail-back-btn" style="margin-top:16px;">&larr; Back to applications</button>`;
    detail.classList.remove("hidden");
    document.getElementById("detail-back-btn").addEventListener("click", () => {
      detail.classList.add("hidden");
      detail.innerHTML = "";
    });
  } catch (err) {
    showToast("Error", err.message);
  }
}

async function withdrawApplication(applicationId) {
  if (!confirm("Withdraw this application? This cannot be undone.")) return;
  try {
    await api.post(`/api/placement/applications/${applicationId}/withdraw`);
    showToast("Withdrawn", "Application withdrawn.");
    loadApplications();
  } catch (err) {
    showToast("Withdraw failed", err.message);
  }
}

// ------------------------------------------------------------------
// Companies & targets
// ------------------------------------------------------------------

async function loadCompanies() {
  const list = document.getElementById("companies-list");
  list.innerHTML = '<div class="state-box"><div class="spinner"></div><p>Loading companies...</p></div>';
  const q = document.getElementById("company-search").value.trim();
  const industry = document.getElementById("company-industry").value.trim();
  const params = new URLSearchParams({ page: companyPage, size: 10 });
  if (q) params.set("q", q);
  if (industry) params.set("industry", industry);
  try {
    const res = await api.get("/api/placement/companies?" + params.toString());
    const data = res.data;
    companyTotalPages = Math.max(1, data.totalPages || 1);
    list.innerHTML = "";
    if (!data.content || data.content.length === 0) {
      list.innerHTML = '<div class="state-box"><p>No companies found.</p></div>';
    } else {
      data.content.forEach((c) => {
        const row = document.createElement("div");
        row.className = "company-row";
        row.innerHTML = `
          <div>
            <div class="d-title">${escapeHtml(c.name)}</div>
            <div class="d-meta">${escapeHtml(c.industry || "")} &middot; ${escapeHtml(c.location || "")} &middot; ${c.openDriveCount} open drive(s)</div>
          </div>
          <div class="d-right">
            <a class="nav-btn" href="javascript:void(0)" data-company-detail="${c.id}">Details</a>
            <button class="nav-btn" data-target="${c.id}">&#9733; Target</button>
          </div>`;
        row.querySelector("[data-company-detail]").addEventListener("click", async () => {
          try {
            const d = await api.get("/api/placement/companies/" + c.id);
            const req = d.data.requirements;
            let reqText = "No requirements published.";
            if (req) {
              reqText = `CGPA &ge; ${req.minimumCgpa ?? "—"}, backlogs &le; ${req.maximumBacklogs ?? "—"}, degree: ${req.requiredDegree ?? "—"}, branch: ${req.requiredBranch ?? "—"}`;
            }
            showToast("Details", `${c.name}: ${d.data.description || "No description."} ${reqText}`);
          } catch (err) {
            showToast("Error", err.message);
          }
        });
        row.querySelector("[data-target]").addEventListener("click", () => addTarget(c.id));
        list.appendChild(row);
      });
    }
  } catch (err) {
    list.innerHTML = `<div class="state-box"><p>${escapeHtml(err.message)}</p></div>`;
  }
}

async function addTarget(companyId) {
  try {
    await api.post("/api/placement/targets/" + companyId);
    showToast("Added", "Company added to your target list.");
    loadTargets();
  } catch (err) {
    showToast("Failed", err.message);
  }
}

async function loadTargets() {
  const list = document.getElementById("targets-list");
  try {
    const res = await api.get("/api/placement/targets");
    const targets = res.data || [];
    if (targets.length === 0) {
      list.innerHTML = '<div class="state-box"><p>No target companies yet - add some above.</p></div>';
      return;
    }
    list.innerHTML = targets.map((t) => {
      const m = t.match || {};
      const cls = (m.matchScore || 0) >= 70 ? "high" : (m.matchScore || 0) >= 45 ? "mid" : "low";
      const missing = (m.missingSkills || []).map((s) => `<span class="missing">${escapeHtml(s)}</span>`).join("");
      return `
        <div class="company-row">
          <div>
            <div class="d-title">${escapeHtml(t.companyName)}</div>
            <div class="d-meta">${escapeHtml(t.industry || "")} &middot; Eligibility: ${m.eligibility || "N/A"}</div>
            ${missing ? `<div style="margin-top:8px;" class="skill-chips">${missing}</div>` : ""}
          </div>
          <div class="d-right">
            <span class="match-chip ${cls}">Match ${m.matchScore || 0}%</span>
            <button class="nav-btn" data-untarget="${t.companyId}">Remove</button>
          </div>
        </div>`;
    }).join("");
    list.querySelectorAll("[data-untarget]").forEach((btn) => {
      btn.addEventListener("click", () => removeTarget(btn.dataset.untarget));
    });
  } catch (err) {
    list.innerHTML = `<div class="state-box"><p>${escapeHtml(err.message)}</p></div>`;
  }
}

async function removeTarget(companyId) {
  try {
    await api.delete("/api/placement/targets/" + companyId);
    loadTargets();
  } catch (err) {
    showToast("Failed", err.message);
  }
}

// ------------------------------------------------------------------
// Notifications
// ------------------------------------------------------------------

async function loadNotifications() {
  const list = document.getElementById("notifications-list");
  list.innerHTML = '<div class="state-box"><div class="spinner"></div><p>Loading notifications...</p></div>';
  try {
    const res = await api.get("/api/placement/notifications");
    const items = res.data || [];
    if (items.length === 0) {
      list.innerHTML = '<div class="state-box"><p>No notifications yet.</p></div>';
      return;
    }
    list.innerHTML = items.map((n) => `
      <div class="notif-item ${n.read ? "" : "unread"}">
        <strong>${escapeHtml(n.title)}</strong>
        ${n.read ? "" : " <span class='applied-mark'>NEW</span>"}
        <p style="margin-top:4px;">${escapeHtml(n.message)}</p>
        <span class="n-time">${escapeHtml(n.type)} &middot; ${formatDate(n.createdAt)}</span>
      </div>`).join("");
  } catch (err) {
    list.innerHTML = `<div class="state-box"><p>${escapeHtml(err.message)}</p></div>`;
  }
}

async function markAllRead() {
  try {
    await api.put("/api/placement/notifications/read-all");
    loadNotifications();
  } catch (err) {
    showToast("Failed", err.message);
  }
}

// ------------------------------------------------------------------
// Helpers
// ------------------------------------------------------------------

function showToast(title, message) {
  const toast = document.getElementById("toast");
  document.getElementById("toast-title").textContent = title;
  document.getElementById("toast-message").textContent = message;
  toast.classList.remove("hidden");
  setTimeout(() => toast.classList.add("hidden"), 6000);
}

function formatDate(value) {
  if (!value) return "";
  const d = new Date(value);
  return isNaN(d.getTime()) ? value : d.toLocaleString();
}

function escapeHtml(s) {
  return String(s ?? "").replace(/[&<>"']/g, (c) => ({
    "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;",
  }[c]));
}

function escapeAttr(s) {
  return escapeHtml(s).replace(/`/g, "&#96;");
}

function value(form, key) {
  const raw = form.get(key);
  return raw && String(raw).trim() ? String(raw).trim() : null;
}

function label(s) {
  return String(s || "").replaceAll("_", " ").toLowerCase().replace(/\b\w/g, (c) => c.toUpperCase());
}
