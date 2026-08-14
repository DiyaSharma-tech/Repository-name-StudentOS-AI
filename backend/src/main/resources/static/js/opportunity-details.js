const TYPE_LABELS = {
  JOB: "Job", FULL_TIME: "Full-time", PART_TIME: "Part-time", CONTRACT: "Contract",
  INTERNSHIP: "Internship", APPRENTICESHIP: "Apprenticeship",
  FREELANCE: "Freelance", HACKATHON: "Hackathon", COMPETITION: "Competition",
  SCHOLARSHIP: "Scholarship", CERTIFICATION: "Certification", OTHER: "Opportunity",
};

const ACTION_LINKS = {
  IMPROVE_RESUME: "/resume.html",
  PRACTICE_CODING: "/coding.html",
  START_INTERVIEW: "/interview.html",
  OPEN_ROADMAP: "/roadmap.html",
};

let opportunityId = null;
let detail = null;

function initDetail() {
  document.getElementById("logout-btn").addEventListener("click", () => auth.logout());
  const params = new URLSearchParams(window.location.search);
  opportunityId = params.get("id");
  if (!opportunityId) {
    window.location.href = "/opportunities.html";
    return;
  }
  loadDetail();
}

async function loadDetail() {
  const root = document.getElementById("detail-root");
  try {
    const res = await api.get(`/api/opportunities/${opportunityId}`);
    detail = res.data;
    render(detail);
  } catch (err) {
    root.innerHTML = `<div class="state-box"><p>${escapeHtml(err.message)}</p></div>`;
  }
}

function render(d) {
  const o = d.card;
  const m = d.match;
  const e = d.eligibility;
  const root = document.getElementById("detail-root");

  const typeLabel = TYPE_LABELS[o.type] ?? o.type;
  const deadline = o.applicationDeadline
    ? `<div class="opp-deadline ${o.deadlinePassed ? "deadline-passed" : o.daysRemaining !== null && o.daysRemaining <= 3 ? "deadline-soon" : ""}">
         Deadline ${formatDate(o.applicationDeadline)}${o.deadlinePassed ? " · passed" : o.daysRemaining !== null ? ` · ${o.daysRemaining} day${o.daysRemaining === 1 ? "" : "s"} left` : ""}
       </div>`
    : "";

  const matchBars = [
    ["Skill match", m.skillMatch],
    ["Resume match", m.resumeMatch],
    ["Career relevance", m.careerRelevance],
    ["Experience match", m.experienceMatch],
    ["Eligibility", m.eligibilityScore],
  ].map(([label, value]) => `
    <div class="match-row">
      <div class="match-row-head"><span>${label}</span><strong>${value}%</strong></div>
      <div class="match-track"><div class="match-fill fill-${pillClass(value)}" style="width:${value}%"></div></div>
    </div>`).join("");

  const checks = e.checks && e.checks.length
    ? `<table class="checks-table">
         <thead><tr><th>Requirement</th><th>Required</th><th>Your value</th><th>Status</th></tr></thead>
         <tbody>${e.checks.map((c) => `
           <tr class="${c.verified ? (c.passed ? "row-pass" : "row-fail") : "row-unknown"}">
             <td>${escapeHtml(c.requirement)}</td>
             <td>${escapeHtml(c.required || "—")}</td>
             <td>${escapeHtml(c.student || "not provided")}</td>
             <td>${c.verified ? (c.passed ? "Passed" : "Failed") : "Unverified"}</td>
           </tr>`).join("")}
         </tbody>
       </table>`
    : `<p class="muted">No eligibility requirements configured for this opportunity.</p>`;

  const skills = (o.requiredSkills || []).map((s) =>
    `<span class="skill-chip">${escapeHtml(s)}</span>`).join("");
  const preferred = (o.preferredSkills || []).map((s) =>
    `<span class="skill-chip chip-alt">${escapeHtml(s)}</span>`).join("");
  const missing = (m.missingSkills || []).map((s) =>
    `<span class="skill-chip chip-missing">${escapeHtml(s)}</span>`).join("");
  const matching = (m.matchingSkills || []).map((s) =>
    `<span class="skill-chip chip-match">${escapeHtml(s)}</span>`).join("");
  const projects = (m.relevantProjects || []).map((p) =>
    `<span class="skill-chip">${escapeHtml(p)}</span>`).join("");
  const keywords = (m.resumeMissingKeywords || []).map((k) =>
    `<span class="skill-chip chip-missing">${escapeHtml(k)}</span>`).join("");

  const canApply = o.status === "ACTIVE" && !o.deadlinePassed;
  const applied = o.applied;
  const statusNote = !canApply
    ? `<div class="status-note">${o.status === "CLOSED" ? "Applications are closed for this opportunity." : o.status === "EXPIRED" ? "The application deadline has passed." : o.status === "DRAFT" ? "This opportunity is not yet open." : "This opportunity is not open for applications."}</div>`
    : "";

  root.innerHTML = `
    <div class="card detail-hero">
      <div class="detail-title-row">
        <div>
          <div class="opp-badges">
            <span class="type-pill">${typeLabel}</span>
            <span class="status-pill status-${o.status ? o.status.toLowerCase() : "unknown"}">${o.status || "Unknown"}</span>
            ${o.saved ? `<span class="elig-pill elig-saved">Saved</span>` : ""}
          </div>
          <h1>${escapeHtml(o.title)}</h1>
          <div class="opp-meta">
            ${escapeHtml(o.companyName || "Open opportunity")} ·
            ${escapeHtml(o.role || "General role")} ·
            ${escapeHtml(o.location || (o.remote ? "Remote" : "Location TBD"))}
            ${o.remote ? " · Remote friendly" : ""}
            ${o.employmentType ? ` · ${escapeHtml(o.employmentType)}` : ""}
            ${o.experienceLevel ? ` · ${escapeHtml(o.experienceLevel)}` : ""}
          </div>
          <div class="opp-meta">${o.salaryMin || o.salaryMax ? `${salaryText(o)} ${o.currency || ""}` : "Salary not disclosed"}</div>
          ${deadline}
          <div class="opp-meta muted">Source: ${escapeHtml(o.source || "INTERNAL")} · Published ${formatDate(o.publishedAt)}</div>
        </div>
        <div class="match-ring">
          <div class="ring-score">${m.overallMatch}%</div>
          <div class="ring-label">Overall match</div>
        </div>
      </div>

      ${statusNote}
      <div class="detail-actions">
        <button class="nav-btn primary-btn" id="apply-btn" ${applied || !canApply ? "disabled" : ""}>
          ${applied ? `Applied (${escapeHtml(o.applicationStatus || "")})` : "Apply now"}
        </button>
        <button class="nav-btn" id="save-btn">${o.saved ? "Saved" : "Save for later"}</button>
        <button class="nav-btn" id="analyze-btn">Analyze with AI</button>
        <a class="nav-btn" href="/opportunity-match.html?id=${o.id}">Match breakdown</a>
      </div>
    </div>

    <div class="card">
      <h3>Eligibility checks</h3>
      <div class="elig-summary elig-${e.status ? e.status.toLowerCase() : "unknown"}">${escapeHtml(e.status || "UNKNOWN")}</div>
      ${checks}
    </div>

    <div class="card">
      <h3>Match breakdown</h3>
      <div class="opp-meta muted">${escapeHtml(m.matchLevel || "MATCH")} · ${escapeHtml(m.formula || "Deterministic score from available profile and opportunity data.")}</div>
      <div class="match-bars">${matchBars}</div>
      ${m.explanation && m.explanation.length ? `<ul class="match-explainer">${m.explanation.map((x) => `<li>${escapeHtml(x)}</li>`).join("")}</ul>` : ""}
      ${matching ? `<div class="skill-group"><span class="group-label">Matching skills</span><div class="skill-row">${matching}</div></div>` : ""}
      ${missing ? `<div class="skill-group"><span class="group-label">Missing skills</span><div class="skill-row">${missing}</div></div>` : ""}
      ${keywords ? `<div class="skill-group"><span class="group-label">Add these keywords to your resume</span><div class="skill-row">${keywords}</div></div>` : ""}
      ${projects ? `<div class="skill-group"><span class="group-label">Relevant projects on your resume</span><div class="skill-row">${projects}</div></div>` : ""}
      <div class="detail-actions">
        <a class="nav-btn" href="/resume.html">Improve resume</a>
        <a class="nav-btn" href="/roadmap.html">Open roadmap</a>
        <a class="nav-btn" href="/coding.html">Practice coding</a>
        <a class="nav-btn" href="/interview.html">Mock interview</a>
      </div>
    </div>

    <div class="card">
      <h3>Description</h3>
      <div class="opp-description">${escapeHtml(d.description || "No description provided.")}</div>
      ${skills ? `<div class="skill-group"><span class="group-label">Required skills</span><div class="skill-row">${skills}</div></div>` : ""}
      ${preferred ? `<div class="skill-group"><span class="group-label">Preferred skills</span><div class="skill-row">${preferred}</div></div>` : ""}
    </div>

    <div class="card hidden" id="ai-analysis-card">
      <h3>AI analysis</h3>
      <div id="ai-analysis-content"><div class="state-box"><div class="spinner"></div><p>Analyzing...</p></div></div>
    </div>

    <div class="card hidden" id="similar-card">
      <h3>Similar opportunities</h3>
      <div id="similar-list"></div>
    </div>
  `;

  document.getElementById("save-btn").addEventListener("click", toggleSave);
  document.getElementById("analyze-btn").addEventListener("click", analyzeWithAi);
  const applyBtn = document.getElementById("apply-btn");
  if (applyBtn && !applyBtn.disabled) {
    applyBtn.addEventListener("click", applyNow);
  }
  loadSimilar();
}

// ------------------------------------------------------------------
// Actions
// ------------------------------------------------------------------

async function toggleSave() {
  const btn = document.getElementById("save-btn");
  const isSaved = btn.textContent === "Saved";
  try {
    if (isSaved) {
      await api.delete(`/api/opportunities/${opportunityId}/save`);
      btn.textContent = "Save for later";
      showToast("Removed from saved");
    } else {
      await api.post(`/api/opportunities/${opportunityId}/save`, {});
      btn.textContent = "Saved";
      showToast("Saved — deadline reminders will be sent");
    }
  } catch (err) {
    showToast(err.message);
  }
}

async function openApplyModal() {
  const dialog = document.getElementById("apply-dialog");
  const select = document.getElementById("resume-select");
  const summary = document.getElementById("apply-summary-info");
  const o = detail.card;

  summary.textContent = `Applying to ${o.title} at ${o.companyName || "Organization"}`;

  try {
    const res = await api.get("/api/resume");
    const resumes = res.data || [];
    if (resumes.length === 0) {
      select.innerHTML = '<option value="">No resumes found — apply without resume</option>';
    } else {
      select.innerHTML = resumes.map((r) =>
        `<option value="${r.id}">Resume #${r.id} (${r.targetRole || "General"} · ${r.status})</option>`
      ).join("");
    }
  } catch {
    select.innerHTML = '<option value="">Default Profile Resume</option>';
  }

  dialog.showModal();
}

document.getElementById("close-apply-btn")?.addEventListener("click", () => document.getElementById("apply-dialog").close());
document.getElementById("cancel-apply-btn")?.addEventListener("click", () => document.getElementById("apply-dialog").close());

document.getElementById("apply-form")?.addEventListener("submit", async (event) => {
  event.preventDefault();
  const dialog = document.getElementById("apply-dialog");
  const select = document.getElementById("resume-select");
  const coverLetter = document.getElementById("cover-letter-input").value.trim();
  const resumeId = select.value ? Number(select.value) : null;

  dialog.close();
  await submitApplication({ resumeId, coverLetter });
});

async function applyNow() {
  await openApplyModal();
}

async function submitApplication(body) {
  const btn = document.getElementById("apply-btn");
  if (btn) {
    btn.disabled = true;
    btn.textContent = "Submitting...";
  }
  try {
    const res = await api.post(`/api/opportunities/${opportunityId}/apply`, body);
    const result = res.data;
    if (result.externalUrl) {
      window.open(result.externalUrl, "_blank", "noopener,noreferrer");
      if (window.confirm("The official application opened in a new tab. Did you complete it?")) {
        await api.post(`/api/opportunities/applications/${result.applicationId}/confirm`, { applied: true });
        if (btn) btn.textContent = "Applied (APPLIED)";
        showToast("Application recorded — good luck!");
      } else {
        await api.post(`/api/opportunities/applications/${result.applicationId}/confirm`, { applied: false });
        if (btn) btn.textContent = "Tracked (INTERESTED)";
        showToast("Application tracked. You can still apply later.");
      }
    } else {
      if (btn) btn.textContent = "Applied (APPLIED)";
      showToast("Application submitted successfully!");
    }
    await loadDetail();
  } catch (err) {
    if (btn) {
      btn.disabled = false;
      btn.textContent = "Apply now";
    }
    showToast(err.message);
  }
}

async function analyzeWithAi() {
  const card = document.getElementById("ai-analysis-card");
  card.classList.remove("hidden");
  document.getElementById("ai-analysis-content").innerHTML =
    '<div class="state-box"><div class="spinner"></div><p>Analyzing fit and explaining opportunity...</p></div>';
  try {
    const res = await api.post(`/api/opportunities/${opportunityId}/explain`, {});
    const a = res.data;
    const reasons = (a.reasons || []).map((x) => `<li>${escapeHtml(x)}</li>`).join("");
    const prep = (a.preparation || []).map((x) => `<li>${escapeHtml(x)}</li>`).join("");
    const gaps = (a.resumeGaps || []).map((x) => `<span class="skill-chip chip-missing">${escapeHtml(x)}</span>`).join("");
    document.getElementById("ai-analysis-content").innerHTML = `
      <div class="opp-meta muted">Mode: ${escapeHtml(a.mode)} · Priority: <strong>${escapeHtml(a.priority)}</strong></div>
      <p>${escapeHtml(a.summary || "")}</p>
      ${a.matchingSkills && a.matchingSkills.length ? `<div class="skill-group"><span class="group-label">Matching skills</span><div class="skill-row">${a.matchingSkills.map((s) => `<span class="skill-chip chip-match">${escapeHtml(s)}</span>`).join("")}</div></div>` : ""}
      ${a.missingSkills && a.missingSkills.length ? `<div class="skill-group"><span class="group-label">Missing skills</span><div class="skill-row">${a.missingSkills.map((s) => `<span class="skill-chip chip-missing">${escapeHtml(s)}</span>`).join("")}</div></div>` : ""}
      ${gaps ? `<div class="skill-group"><span class="group-label">Resume gaps</span><div class="skill-row">${gaps}</div></div>` : ""}
      ${reasons ? `<div class="skill-group"><span class="group-label">Why</span><ul>${reasons}</ul></div>` : ""}
      ${prep ? `<div class="skill-group"><span class="group-label">Preparation steps</span><ul>${prep}</ul></div>` : ""}`;
  } catch (err) {
    document.getElementById("ai-analysis-content").innerHTML =
      `<p>${escapeHtml(err.message)}</p>`;
  }
}

async function loadSimilar() {
  try {
    const res = await api.get(`/api/opportunities/${opportunityId}/similar?limit=4`);
    const list = res.data;
    if (!list || list.length === 0) return;
    document.getElementById("similar-card").classList.remove("hidden");
    document.getElementById("similar-list").innerHTML = list.map((o) => `
      <div class="similar-item">
        <a class="opp-title" href="/opportunity-details.html?id=${o.id}">${escapeHtml(o.title)}</a>
        <div class="opp-meta">${TYPE_LABELS[o.type] ?? o.type} · ${escapeHtml(o.companyName || "")}</div>
        <div class="opp-meta muted">Match ${o.matchScore ?? "—"}%</div>
      </div>`).join("");
  } catch {
    // non-fatal
  }
}

// ------------------------------------------------------------------
// Helpers
// ------------------------------------------------------------------

function salaryText(o) {
  const fmt = (v) => Number(v).toLocaleString();
  if (o.salaryMin && o.salaryMax) return `${fmt(o.salaryMin)}–${fmt(o.salaryMax)}`;
  if (o.salaryMin) return `from ${fmt(o.salaryMin)}`;
  return `up to ${fmt(o.salaryMax)}`;
}

function formatDate(iso) {
  try {
    return new Date(iso).toLocaleDateString();
  } catch {
    return escapeHtml(iso);
  }
}

function pillClass(score) {
  if (score >= 80) return "high";
  if (score >= 60) return "mid";
  return "low";
}

function showToast(message) {
  const toast = document.getElementById("toast");
  toast.textContent = message;
  toast.classList.remove("hidden");
  clearTimeout(showToast._t);
  showToast._t = setTimeout(() => toast.classList.add("hidden"), 4000);
}

function escapeHtml(s) {
  return String(s ?? "").replace(/[&<>"']/g, (c) => ({
    "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;",
  }[c]));
}

if (!auth.requireAuthentication()) {
  // redirected to login
} else {
  initDetail();
}
