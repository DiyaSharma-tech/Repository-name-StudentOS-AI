/* Resume analysis page: ATS breakdown, AI feedback, job match, history. */

let resumeId = null;

const WEIGHTS = { contact: 5, formatting: 10, education: 10, experience: 15, projects: 15, skills: 20, keyword: 25 };

const COMPONENT_LABELS = {
  contact: "Contact Info",
  formatting: "Formatting & Completeness",
  education: "Education",
  experience: "Experience",
  projects: "Projects",
  skills: "Skills",
  keyword: "Keyword Match",
};

function renderComponents(breakdown) {
  const container = document.getElementById("components");
  container.innerHTML = Object.entries(breakdown)
    .filter(([key]) => key !== "contactScore" && !key.startsWith("contact_"))
    .sort(([a], [b]) => (WEIGHTS[b] || 0) - (WEIGHTS[a] || 0))
    .map(([key, value]) => {
      const weight = WEIGHTS[key] || 0;
      const pct = Math.min(100, Math.max(0, Math.round(Number(value) || 0)));
      return `
        <div class="component">
          <div class="component-head">
            <span>${COMPONENT_LABELS[key] || key}</span>
            <span>${pct} / 100 <small>(weight ${weight}%)</small></span>
          </div>
          <div class="bar"><div class="bar-fill" style="width:${pct}%"></div></div>
        </div>`;
    })
    .join("");
}

function renderList(id, items, fallback) {
  const el = document.getElementById(id);
  el.innerHTML = items && items.length
    ? items.map((item) => `<li>${escapeHtml(item)}</li>`).join("")
    : `<li class="muted">${fallback}</li>`;
}

function renderChips(id, items, emptyText) {
  const el = document.getElementById(id);
  el.innerHTML = items && items.length
    ? items.map((item) => `<span class="chip">${escapeHtml(item)}</span>`).join("")
    : `<span class="muted">${emptyText}</span>`;
}

function renderAnalysis(data) {
  document.getElementById("overall-score").textContent = data.overall;
  document.getElementById("ats-score").textContent = data.ats;
  document.getElementById("summary-score").textContent = data.summary;
  document.getElementById("keyword-count").textContent = (data.matchedKeywords || []).length;

  const ring = document.getElementById("overall-ring");
  const angle = Math.max(0, Math.min(100, data.overall || 0)) * 3.6;
  ring.style.background = `conic-gradient(#1d6fd1 ${angle}deg, #e3eaf2 ${angle}deg 360deg)`;

  const badge = document.getElementById("ats-badge");
  const score = data.ats || 0;
  badge.textContent = score >= 80 ? "Excellent — ready to apply" : score >= 60 ? "Good — some improvements" : score >= 40 ? "Average — needs work" : "Weak — major improvements needed";
  badge.className = "score-hint " + (score >= 80 ? "good-text" : score >= 60 ? "mid-text" : "bad-text");

  document.getElementById("keyword-total").textContent = `of ${data.totalKeywords || 0} targeted`;

  const ai = document.getElementById("ai-badge");
  ai.textContent = data.aiEnabled ? "Enabled" : "Disabled";
  ai.className = "score-num big " + (data.aiEnabled ? "good-text" : "muted");

  renderComponents(data.breakdown || {});
  renderList("strengths", data.strengths, "No strengths identified yet.");
  renderList("weaknesses", data.weaknesses, "No major weaknesses found.");
  renderList("suggestions", data.suggestions, "No suggestions available.");
  renderChips("matched-keywords", data.matchedKeywords, "No keywords matched.");
  renderChips("missing-skills", data.missingSkills, "No missing skills detected.");
  renderHistory();
}

function renderHistory() {
  const body = document.getElementById("history-body");
  body.innerHTML = '<tr><td colspan="6" class="muted">Loading history...</td></tr>';
  api.get(`/api/resume/analysis/history`).then((res) => {
    const rows = res.data || [];
    body.innerHTML = rows.length
      ? rows.map((row, i) => `
          <tr>
            <td>${i + 1}</td>
            <td>${formatDateTime(row.analyzedAt)}</td>
            <td><strong>${row.ats}</strong></td>
            <td>${row.overall}</td>
            <td>${row.aiEnabled ? "AI" : "Rules"}</td>
            <td class="truncate">${escapeHtml(row.aiSummary || "")}</td>
          </tr>`).join("")
      : '<tr><td colspan="6" class="muted">No analyses yet.</td></tr>';
  }).catch(() => {
    body.innerHTML = '<tr><td colspan="6" class="muted">History unavailable.</td></tr>';
  });
}

async function runAnalysis() {
  const loading = document.getElementById("state-loading");
  const error = document.getElementById("state-error");
  loading.classList.remove("hidden");
  error.classList.add("hidden");
  try {
    const result = await api.post(`/api/resume/${resumeId}/analyze`, {});
    if (result.data && result.data.ats !== undefined) {
      renderAnalysis(result.data);
      document.getElementById("analysis").classList.remove("hidden");
    } else {
      await loadExisting();
    }
  } catch (err) {
    loading.classList.add("hidden");
    error.classList.remove("hidden");
    document.getElementById("error-message").textContent = err.message;
  }
  loading.classList.add("hidden");
}

async function loadExisting() {
  try {
    const result = await api.get(`/api/resume/${resumeId}/analysis`);
    renderAnalysis(result.data);
    document.getElementById("analysis").classList.remove("hidden");
  } catch (err) {
    document.getElementById("error-message").textContent = err.message;
    document.getElementById("state-error").classList.remove("hidden");
  }
}

async function runJobMatch() {
  const text = document.getElementById("jd-text").value.trim();
  const resultEl = document.getElementById("match-result");
  if (!text) {
    resultEl.textContent = "Please paste a job description first.";
    resultEl.className = "match-result error";
    return;
  }
  document.getElementById("match-btn").disabled = true;
  resultEl.textContent = "Analyzing job description...";
  resultEl.className = "match-result";
  try {
    const res = await api.post(`/api/resume/${resumeId}/match-job`, { jobDescription: text });
    const data = res.data;
    resultEl.className = "match-result";
    resultEl.innerHTML = `
      <p><strong>Match Score: ${data.matchScore}%</strong> (${data.matchedKeywords.length} of ${data.matchedKeywords.length + data.missingKeywords.length} keywords present)</p>
      ${data.matchedKeywords.length ? `<p class="muted">Present: ${data.matchedKeywords.map(escapeHtml).join(", ")}</p>` : ""}
      ${data.missingKeywords.length ? `<p class="bad-text">Missing: ${data.missingKeywords.map(escapeHtml).join(", ")}</p>` : ""}
      ${data.recommendations.length ? `<p class="muted">Tip: ${data.recommendations[0]}</p>` : ""}`;
  } catch (err) {
    resultEl.className = "match-result error";
    resultEl.textContent = err.message;
  } finally {
    document.getElementById("match-btn").disabled = false;
  }
}

document.addEventListener("DOMContentLoaded", () => {
  document.getElementById("logout-btn").addEventListener("click", () => auth.logout());
  document.getElementById("retry-btn").addEventListener("click", runAnalysis);
  document.getElementById("reanalyze-btn").addEventListener("click", runAnalysis);
  document.getElementById("match-btn").addEventListener("click", runJobMatch);
  document.getElementById("print-btn").addEventListener("click", () => window.print());

  const params = new URLSearchParams(window.location.search);
  const id = params.get("id");
  if (!id) {
    document.getElementById("error-message").textContent = "No resume selected.";
    document.getElementById("state-error").classList.remove("hidden");
    return;
  }
  resumeId = Number(id);
  api.get(`/api/resume/${resumeId}`).then((res) => {
    document.getElementById("resume-title").textContent = res.data.title || "Resume Analysis";
    document.getElementById("resume-meta").textContent =
      `Version ${res.data.versionCount || 1} · ${res.data.status || ""} · Analyzed ${res.data.analyzedAt ? formatDateTime(res.data.analyzedAt) : "never"}`;
    document.getElementById("edit-link").href = `/resume-builder.html?id=${resumeId}`;
  }).catch(() => {});
  runAnalysis();
});
