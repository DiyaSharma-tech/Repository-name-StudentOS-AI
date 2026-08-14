if (!auth.requireAuthentication()) {
  // redirected to login
} else {
  initResults();
}

function initResults() {
  document.getElementById("logout-btn").addEventListener("click", () => auth.logout());
  const id = new URLSearchParams(window.location.search).get("id");
  if (!id) {
    document.getElementById("result-head").innerHTML = `<p class="muted">No interview selected.</p>`;
    return;
  }
  loadResult(id);
}

async function loadResult(id) {
  try {
    const data = (await api.get(`/api/interviews/${id}/result`)).data;
    renderResult(data);
  } catch (error) {
    document.getElementById("result-head").innerHTML =
      `<p class="muted">Could not load results: ${escapeHtml(error.message)}</p>`;
  }
}

function renderResult(d) {
  document.getElementById("result-head").innerHTML = `
    <h1>${escapeHtml(d.title)}</h1>
    <p class="muted">${d.interviewType} · ${d.difficulty} · ${d.status}${d.completedAt ? " · " + new Date(d.completedAt).toLocaleString() : ""}</p>
    <div class="result-score-row">
      <div class="overall-ring big">${d.overallScore == null ? "-" : d.overallScore}<small>/100</small></div>
      <div class="stats-grid">
        ${scoreCell("Technical", d.technicalScore)}
        ${scoreCell("Communication", d.communicationScore)}
        ${scoreCell("Behavioral", d.behavioralScore)}
        ${scoreCell("Coding", d.codingScore)}
        ${scoreCell("Readiness", d.readiness)}
      </div>
    </div>
  `;

  const body = document.getElementById("result-body");
  const sections = [];
  if (d.strengths && d.strengths.length) {
    sections.push(`<div class="card feedback-list ok"><h3>Overall strengths</h3><ul>${d.strengths.map(li).join("")}</ul></div>`);
  }
  if (d.weaknesses && d.weaknesses.length) {
    sections.push(`<div class="card feedback-list warn"><h3>Areas to improve</h3><ul>${d.weaknesses.map(li).join("")}</ul></div>`);
  }
  if (d.recommendedTopics && d.recommendedTopics.length) {
    sections.push(`<div class="card feedback-list info"><h3>Recommended focus topics</h3><ul>${d.recommendedTopics.map(li).join("")}</ul></div>`);
  }

  const reviews = (d.questions || []).map((q) => `
    <details class="card review-item">
      <summary>
        <span class="q-num">Q${q.questionNumber}</span>
        <span class="q-title">${escapeHtml(q.question)}</span>
        <span class="score-chip">${q.overallScore == null ? "-" : q.overallScore}<small>/100</small></span>
      </summary>
      <div class="review-body">
        <p class="muted small"><strong>Your answer:</strong> ${escapeHtml(q.answer || "(no answer)")}</p>
        ${q.feedback ? `<p><strong>AI feedback:</strong> ${escapeHtml(q.feedback)}</p>` : ""}
        ${q.strengths && q.strengths.length ? `<div class="feedback-list ok"><h4>Strengths</h4><ul>${q.strengths.map(li).join("")}</ul></div>` : ""}
        ${q.weaknesses && q.weaknesses.length ? `<div class="feedback-list warn"><h4>Weaknesses</h4><ul>${q.weaknesses.map(li).join("")}</ul></div>` : ""}
        ${q.improvementSuggestions && q.improvementSuggestions.length
          ? `<div class="feedback-list info"><h4>Improvement suggestions</h4><ul>${q.improvementSuggestions.map(li).join("")}</ul></div>`
          : ""}
      </div>
    </details>`).join("");

  sections.push(`<div class="card"><h3>Question review</h3>${reviews || '<p class="muted small">No questions recorded.</p>'}</div>`);
  body.innerHTML = sections.join("");
}

function scoreCell(label, value) {
  const text = value == null ? "-" : typeof value === "string" ? value : `${value}/100`;
  return `<div class="stat-cell"><span class="stat-value">${escapeHtml(text)}</span><span class="stat-label">${label}</span></div>`;
}

function li(item) {
  return `<li>${escapeHtml(item)}</li>`;
}

function escapeHtml(value) {
  return String(value == null ? "" : value)
    .replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;").replace(/'/g, "&#39;");
}
