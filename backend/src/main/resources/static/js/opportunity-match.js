if (!auth.requireAuthentication()) {
  // redirected to login
} else {
  initMatch();
}

const TYPE_LABELS = {
  JOB: "Job", INTERNSHIP: "Internship", APPRENTICESHIP: "Apprenticeship",
  FREELANCE: "Freelance", HACKATHON: "Hackathon", COMPETITION: "Competition",
  SCHOLARSHIP: "Scholarship", CERTIFICATION: "Certification", OTHER: "Opportunity",
};

let opportunityId = null;

function initMatch() {
  document.getElementById("logout-btn").addEventListener("click", () => auth.logout());
  const params = new URLSearchParams(window.location.search);
  opportunityId = params.get("id");
  if (!opportunityId) {
    window.location.href = "/opportunities.html";
    return;
  }
  loadMatch();
}

async function loadMatch() {
  const root = document.getElementById("match-root");
  try {
    const [matchRes, eligRes] = await Promise.all([
      api.get(`/api/opportunities/${opportunityId}/match`),
      api.get(`/api/opportunities/${opportunityId}/eligibility`),
    ]);
    render(matchRes.data, eligRes.data);
  } catch (err) {
    root.innerHTML = `<div class="state-box"><p>${escapeHtml(err.message)}</p></div>`;
  }
}

function render(m, e) {
  const root = document.getElementById("match-root");
  const bars = [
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

  const matching = (m.matchingSkills || []).map((s) =>
    `<span class="skill-chip chip-match">${escapeHtml(s)}</span>`).join("");
  const missing = (m.missingSkills || []).map((s) =>
    `<span class="skill-chip chip-missing">${escapeHtml(s)}</span>`).join("");
  const preferred = (m.matchingPreferred || []).map((s) =>
    `<span class="skill-chip chip-alt">${escapeHtml(s)}</span>`).join("");
  const keywords = (m.resumeMissingKeywords || []).map((k) =>
    `<span class="skill-chip chip-missing">${escapeHtml(k)}</span>`).join("");
  const projects = (m.relevantProjects || []).map((p) =>
    `<span class="skill-chip">${escapeHtml(p)}</span>`).join("");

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

  root.innerHTML = `
    <div class="card detail-hero">
      <h1>Match Breakdown</h1>
      <div class="opp-meta">Deterministic score — how this opportunity compares to your profile</div>
      <div class="match-ring big-ring">
        <div class="ring-score">${m.overallMatch}%</div>
        <div class="ring-label">Overall match</div>
      </div>
      <div class="opp-meta muted">
        Components: skill ${m.skillMatch}% · resume ${m.resumeMatch}% · career ${m.careerRelevance}% · experience ${m.experienceMatch}% · eligibility ${m.eligibilityScore}%
      </div>
    </div>

    <div class="card">
      <h3>Component scores</h3>
      <div class="match-bars">${bars}</div>
    </div>

    <div class="card">
      <h3>Skills</h3>
      ${matching ? `<div class="skill-group"><span class="group-label">Matching required skills (${(m.matchingSkills || []).length}/${m.totalRequiredSkills ?? "?"})</span><div class="skill-row">${matching}</div></div>` : ""}
      ${missing ? `<div class="skill-group"><span class="group-label">Missing required skills</span><div class="skill-row">${missing}</div></div>` : ""}
      ${preferred ? `<div class="skill-group"><span class="group-label">Matched preferred skills</span><div class="skill-row">${preferred}</div></div>` : ""}
    </div>

    <div class="card">
      <h3>Resume insights</h3>
      ${projects ? `<div class="skill-group"><span class="group-label">Relevant projects found</span><div class="skill-row">${projects}</div></div>` : `<p class="muted">No directly relevant projects found.</p>`}
      ${keywords ? `<div class="skill-group"><span class="group-label">Add these keywords to your resume</span><div class="skill-row">${keywords}</div></div>` : ""}
      <div class="detail-actions">
        <a class="nav-btn" href="/resume.html">Improve resume</a>
        <a class="nav-btn" href="/roadmap.html">Open roadmap</a>
      </div>
    </div>

    <div class="card">
      <h3>Eligibility checks</h3>
      <div class="elig-summary elig-${e.status ? e.status.toLowerCase() : "unknown"}">${escapeHtml(e.status || "UNKNOWN")}</div>
      ${checks}
    </div>
  `;
}

function pillClass(score) {
  if (score >= 80) return "high";
  if (score >= 60) return "mid";
  return "low";
}

function escapeHtml(s) {
  return String(s ?? "").replace(/[&<>"']/g, (c) => ({
    "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;",
  }[c]));
}
