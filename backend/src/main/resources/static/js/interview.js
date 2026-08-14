if (!auth.requireAuthentication()) {
  // redirected to login
} else {
  initInterview();
}

function initInterview() {
  document.getElementById("logout-btn").addEventListener("click", () => auth.logout());
  document.getElementById("start-form").addEventListener("submit", startInterview);
  loadAnalytics();
  loadHistory();
}

async function startInterview(e) {
  e.preventDefault();
  const btn = document.getElementById("start-btn");
  const err = document.getElementById("start-error");
  err.classList.add("hidden");
  btn.disabled = true;
  btn.textContent = "Preparing interview...";

  const body = {
    interviewType: document.getElementById("interview-type").value,
    role: document.getElementById("interview-role").value.trim(),
    company: document.getElementById("interview-company").value.trim(),
    difficulty: document.getElementById("interview-difficulty").value,
    numberOfQuestions: parseInt(document.getElementById("interview-count").value, 10),
  };

  try {
    const res = await api.post("/api/interviews", body);
    const data = res.data;
    sessionStorage.setItem("interview_id", data.id);
    sessionStorage.setItem("interview_title", data.title);
    sessionStorage.setItem("interview_total", String(data.totalQuestions));
    window.location.href = "/interview-session.html";
  } catch (error) {
    err.textContent = error.message;
    err.classList.remove("hidden");
    btn.disabled = false;
    btn.textContent = "Start interview";
  }
}

async function loadAnalytics() {
  const box = document.getElementById("analytics-box");
  try {
    const data = (await api.get("/api/interviews/analytics")).data;
    if (!data || data.interviewCount === 0) {
      box.innerHTML = `<p class="muted small">No interviews yet. Your analytics will appear here after your first attempt.</p>`;
      return;
    }
    const dims = [
      ["Average", data.averageScore],
      ["Latest", data.latestScore],
      ["Best", data.highestScore],
      ["Readiness", data.averageReadiness],
    ].map(([label, value]) =>
      `<div class="stat-cell"><span class="stat-value">${value == null ? "-" : value}</span><span class="stat-label">${label}</span></div>`)
      .join("");
    box.innerHTML = `
      <div class="stats-grid small">${dims}</div>
      <p class="muted small" style="margin-top:10px;">${escapeHtml(data.summaryNote || "")}</p>`;
  } catch (error) {
    box.innerHTML = `<p class="muted small">Could not load analytics: ${escapeHtml(error.message)}</p>`;
  }
}

async function loadHistory() {
  const box = document.getElementById("history-box");
  try {
    const list = (await api.get("/api/interviews/history")).data;
    if (!list || list.length === 0) {
      box.innerHTML = `<p class="muted small">No past interviews. Start your first one above.</p>`;
      return;
    }
    const rows = list.map((i) => `
      <div class="history-row">
        <div>
          <strong>${escapeHtml(i.title)}</strong>
          <span class="muted small">${i.interviewType} · ${i.difficulty} · ${new Date(i.createdAt).toLocaleDateString()}</span>
        </div>
        <div class="history-right">
          <span class="tag ${statusClass(i.status)}">${i.status}</span>
          ${i.status === "COMPLETED" && i.overallScore != null
            ? `<span class="score-chip">${i.overallScore}<small>/100</small></span>`
            : ""}
          <a class="btn small" href="/interview-results.html?id=${i.id}">Details</a>
        </div>
      </div>`).join("");
    box.innerHTML = rows;
  } catch (error) {
    box.innerHTML = `<p class="muted small">Could not load history: ${escapeHtml(error.message)}</p>`;
  }
}

function statusClass(status) {
  return status === "COMPLETED" ? "tag-ok" : status === "ABANDONED" ? "tag-muted" : "tag-warn";
}

function escapeHtml(value) {
  return String(value == null ? "" : value)
    .replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;").replace(/'/g, "&#39;");
}
