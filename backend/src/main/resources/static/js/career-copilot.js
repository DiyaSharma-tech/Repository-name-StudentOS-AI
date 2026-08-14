let careerState = null;

if (!auth.requireAuthentication()) {
  // redirected to login
} else {
  loadCareer();
}

function showLoading() {
  document.getElementById("state-loading").classList.remove("hidden");
  document.getElementById("state-error").classList.add("hidden");
  document.getElementById("career-app").classList.add("hidden");
}

function showError(message) {
  document.getElementById("state-loading").classList.add("hidden");
  document.getElementById("state-error").classList.remove("hidden");
  document.getElementById("career-app").classList.add("hidden");
  document.getElementById("error-message").textContent = message;
}

function showApp() {
  document.getElementById("state-loading").classList.add("hidden");
  document.getElementById("state-error").classList.add("hidden");
  document.getElementById("career-app").classList.remove("hidden");
}

function escapeHtml(text) {
  return String(text ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}

async function loadCareer() {
  showLoading();
  try {
    const res = await api.get("/api/career");
    careerState = res.data;
    renderCareer(careerState);
    showApp();
  } catch (err) {
    showError(err.message);
  }
}

function renderCareer(data) {
  const profile = data.profile || {};
  const readiness = data.readiness || {};
  document.getElementById("role-kicker").textContent = profile.dreamCompany ? `Dream company: ${profile.dreamCompany}` : "Career Copilot";
  document.getElementById("target-role").textContent = profile.targetRole || "Career readiness";
  document.getElementById("career-context").textContent = [profile.branch, profile.semester ? `Semester ${profile.semester}` : null, (profile.skills || []).slice(0, 5).join(", ")]
    .filter(Boolean).join(" · ");
  document.getElementById("readiness-score").textContent = readiness.overall == null ? "--" : `${readiness.overall}%`;
  document.getElementById("readiness-state").textContent = (readiness.state || "NOT_READY").replaceAll("_", " ");

  renderNextAction(data.nextBestAction);
  renderReadiness(readiness);
  renderSkillGap(data.skillGap);
  renderResume(data.resume);
  renderCoding(data.coding);
  renderInterview(data.interview);
  renderProjects(data.projects);
  renderOpportunities(data.topOpportunities || []);
  renderPipeline(data.applicationPipeline);
}

function renderNextAction(action) {
  const el = document.getElementById("next-action");
  if (!action) {
    el.innerHTML = `<p class="muted">No career action is available yet.</p>`;
    return;
  }
  el.innerHTML = `
    <div class="action-card priority-${escapeHtml((action.priority || "MEDIUM").toLowerCase())}">
      <div>
        <span>${escapeHtml(action.type || "ACTION")}</span>
        <h3>${escapeHtml(action.title)}</h3>
        <p>${escapeHtml(action.reason)}</p>
      </div>
      <a class="primary-btn" href="${escapeHtml(action.route || "/dashboard.html")}">Open</a>
    </div>`;
}

function bar(label, value, source, reason) {
  const hasScore = value !== null && value !== undefined;
  const score = hasScore ? Math.max(0, Math.min(100, Number(value))) : 0;
  return `
    <div class="bar-item">
      <div class="bar-label"><strong>${escapeHtml(label)}</strong><span>${hasScore ? `${score}%` : "No data"}</span></div>
      <div class="bar-track"><div class="bar-fill" style="width:${score}%"></div></div>
      <small>${escapeHtml(source)} · ${escapeHtml(reason || "")}</small>
    </div>`;
}

function renderReadiness(readiness) {
  const dims = readiness.dimensions || [];
  document.getElementById("readiness-dimensions").innerHTML = dims.length
    ? dims.map((d) => bar(d.name, d.score, d.source, d.reason)).join("")
    : `<p class="muted">Complete profile, resume, coding or interview activity to build readiness evidence.</p>`;
}

function chips(items, empty) {
  if (!items || items.length === 0) return `<p class="muted">${escapeHtml(empty)}</p>`;
  return `<div class="chips">${items.map((item) => `<span>${escapeHtml(item)}</span>`).join("")}</div>`;
}

function renderSkillGap(gap) {
  const el = document.getElementById("skill-gap");
  if (!gap) {
    el.innerHTML = `<p class="muted">No target role is available.</p>`;
    return;
  }
  const evidence = (gap.evidence || []).map((e) => `
    <div class="evidence-row">
      <strong>${escapeHtml(e.skill)}</strong>
      <span class="confidence ${escapeHtml(String(e.confidence || "unknown").toLowerCase())}">${escapeHtml(e.confidence || "UNKNOWN")}</span>
      <small>${escapeHtml((e.sources || []).join(", ") || "No evidence")}</small>
    </div>`).join("");
  el.innerHTML = `
    <div class="split">
      <div><h3>Strong</h3>${chips(gap.strongSkills, "No strong target-role skills yet.")}</div>
      <div><h3>Missing</h3>${chips(gap.missingSkills, "No missing target-role skills detected.")}</div>
    </div>
    <div class="evidence-list">${evidence}</div>`;
}

function renderResume(resume) {
  const el = document.getElementById("resume-intel");
  if (!resume || !resume.available) {
    el.innerHTML = `<p class="muted">No resume analysis is available.</p><a class="primary-btn" href="/resume.html">Build Resume</a>`;
    return;
  }
  el.innerHTML = `
    <div class="metric-row">
      <div><strong>${resume.score ?? "--"}</strong><span>AI score</span></div>
      <div><strong>${resume.atsScore ?? "--"}</strong><span>ATS</span></div>
      <div><strong>${resume.alignment ?? "--"}</strong><span>Alignment</span></div>
    </div>
    ${chips(resume.missingSkills, "No resume skill gaps detected.")}
    <ul>${(resume.recommendations || []).map((r) => `<li>${escapeHtml(r)}</li>`).join("")}</ul>`;
}

function renderCoding(coding) {
  const el = document.getElementById("coding-intel");
  if (!coding) return;
  el.innerHTML = `
    <div class="metric-row">
      <div><strong>${coding.solved}</strong><span>Solved</span></div>
      <div><strong>${coding.attempted}</strong><span>Attempted</span></div>
      <div><strong>${coding.successRate ?? "--"}</strong><span>Success</span></div>
    </div>
    <p class="muted">${escapeHtml(coding.recommendation)}</p>
    <h3>Weak Topics</h3>${chips(coding.weakTopics, "No weak coding topics are recorded.")}
    <h3>Strong Topics</h3>${chips(coding.strongTopics, "Strong topics appear after repeated solves.")}`;
}

function renderInterview(interview) {
  const el = document.getElementById("interview-intel");
  if (!interview || !interview.available) {
    el.innerHTML = `<p class="muted">No mock interview analytics are available.</p>`;
    return;
  }
  el.innerHTML = `
    <div class="metric-row">
      <div><strong>${interview.averageScore ?? "--"}</strong><span>Average</span></div>
      <div><strong>${interview.latestScore ?? "--"}</strong><span>Latest</span></div>
    </div>
    <p class="muted">${escapeHtml(interview.weakestCategory || "Weakest category not detected.")}</p>
    <p>${escapeHtml(interview.recommendation)}</p>`;
}

function renderProjects(projects) {
  const el = document.getElementById("project-intel");
  if (!projects || projects.total === 0) {
    el.innerHTML = `<p class="muted">No portfolio projects are available yet.</p><a class="primary-btn" href="/portfolio.html">Add Project</a>`;
    return;
  }
  el.innerHTML = `
    <div class="metric-row">
      <div><strong>${projects.total}</strong><span>Total</span></div>
      <div><strong>${projects.completed}</strong><span>Complete</span></div>
      <div><strong>${projects.featured}</strong><span>Featured</span></div>
    </div>
    <p class="muted">${escapeHtml(projects.recommendation)}</p>
    <h3>Technology Evidence</h3>${chips(projects.technologies, "No project technologies are recorded.")}`;
}

function renderOpportunities(list) {
  const el = document.getElementById("opportunity-intel");
  if (!list.length) {
    el.innerHTML = `<p class="muted">No recommended opportunities are available yet.</p>`;
    return;
  }
  el.innerHTML = list.map((o) => `
    <a class="opportunity-card" href="${escapeHtml(o.actionUrl || "/opportunities.html")}">
      <span>${escapeHtml(o.eligibility || "ELIGIBILITY_UNKNOWN")} · ${o.matchScore ?? "--"}% match</span>
      <strong>${escapeHtml(o.title)}</strong>
      <small>${escapeHtml(o.recommendation)}</small>
      <em>${escapeHtml((o.missingSkills || []).slice(0, 3).join(", ") || "No major missing skills")}</em>
    </a>`).join("");
}

function renderPipeline(pipeline) {
  const el = document.getElementById("pipeline-intel");
  if (!pipeline) return;
  el.innerHTML = `
    <div class="metric-row compact">
      <div><strong>${pipeline.applied}</strong><span>Applied</span></div>
      <div><strong>${pipeline.shortlisted}</strong><span>Shortlist</span></div>
      <div><strong>${pipeline.interview}</strong><span>Interview</span></div>
      <div><strong>${pipeline.selected}</strong><span>Offers</span></div>
    </div>
    <p class="muted">${escapeHtml(pipeline.nextAction)}</p>`;
}

document.getElementById("retry-btn").addEventListener("click", loadCareer);
document.getElementById("logout-btn").addEventListener("click", () => auth.logout());
document.getElementById("sync-study-plan-btn").addEventListener("click", async () => {
  const btn = document.getElementById("sync-study-plan-btn");
  btn.disabled = true;
  try {
    await api.post("/api/career/sync-study-plan");
    await loadCareer();
  } finally {
    btn.disabled = false;
  }
});

document.getElementById("ask-form").addEventListener("submit", async (event) => {
  event.preventDefault();
  const answer = document.getElementById("ask-answer");
  const input = document.getElementById("ask-input");
  answer.classList.remove("hidden");
  answer.textContent = "Thinking...";
  try {
    const res = await api.post("/api/career/ask", { question: input.value });
    answer.innerHTML = `
      <p>${escapeHtml(res.data.answer)}</p>
      <div class="chips">${(res.data.actions || []).map((a) => `<a href="${escapeHtml(a.route)}">${escapeHtml(a.title)}</a>`).join("")}</div>`;
  } catch (err) {
    answer.textContent = err.message;
  }
});
