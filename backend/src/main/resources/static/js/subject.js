if (!auth.requireAuthentication()) {
  // redirected to login
} else {
  initSubject();
}

function parseSubjectId() {
  const raw = new URLSearchParams(window.location.search).get("id");
  const id = Number(raw);
  if (!raw || !Number.isInteger(id) || id <= 0) {
    return null;
  }
  return id;
}

function showLoading() {
  document.getElementById("state-loading").classList.remove("hidden");
  document.getElementById("state-error").classList.add("hidden");
  document.getElementById("subject").classList.add("hidden");
}

function showError(title, message) {
  document.getElementById("state-loading").classList.add("hidden");
  document.getElementById("state-error").classList.remove("hidden");
  document.getElementById("subject").classList.add("hidden");
  document.getElementById("error-title").textContent = title;
  document.getElementById("error-message").textContent = message;
}

function showSubject() {
  document.getElementById("state-loading").classList.add("hidden");
  document.getElementById("state-error").classList.add("hidden");
  document.getElementById("subject").classList.remove("hidden");
}

function escapeHtml(text) {
  return String(text ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}

function difficultyClass(difficulty) {
  return String(difficulty || "").toLowerCase();
}

async function initSubject() {
  const id = parseSubjectId();
  if (id == null) {
    showError("Invalid subject.", "The subject id in the URL is not valid.");
    return;
  }
  showLoading();
  try {
    const res = await api.get(`/api/classroom/subjects/${id}`);
    renderSubject(res.data);
    showSubject();
  } catch (err) {
    showError("Unable to load subject.", err.message || "Please try again.");
  }
}

function renderSubject(s) {
  document.getElementById("subject-title").textContent = `${s.icon} ${s.name}`;
  document.getElementById("subject-description").textContent = s.description;
  document.getElementById("subject-pct").textContent = `${s.progressPercentage}%`;
  document.getElementById("subject-bar").style.width = `${s.progressPercentage}%`;
  document.getElementById("subject-detail").textContent =
    `${s.completedTopics} of ${s.totalTopics} topics completed.`;

  const container = document.getElementById("topics-content");
  if (!s.topics || s.topics.length === 0) {
    container.innerHTML = `<p class="empty-note">No topics are available in this subject yet.</p>`;
    return;
  }
  const allDone = s.topics.every((t) => t.completed);
  if (allDone) {
    container.innerHTML = `<p class="empty-note">🎉 You have completed all available topics in this subject.</p>`;
    return;
  }
  container.innerHTML = s.topics.map((t) => {
    const statusTag = t.completed
      ? `<span class="status-tag done">✓ Completed</span>`
      : `<span class="status-tag pending">Incomplete</span>`;
    return `
      <a class="topic-row" href="/topic.html?id=${t.id}">
        <span class="topic-num">${String(t.displayOrder).padStart(2, "0")}</span>
        <div class="topic-main">
          <div class="topic-title">${escapeHtml(t.title)}</div>
          <div class="topic-desc">${escapeHtml(t.description)}</div>
        </div>
        <span class="chip ${difficultyClass(t.difficulty)}">${escapeHtml(t.difficulty)}</span>
        <span>${t.estimatedMinutes}m</span>
        ${statusTag}
      </a>`;
  }).join("");
}

document.getElementById("retry-btn").addEventListener("click", initSubject);
document.getElementById("logout-btn").addEventListener("click", () => auth.logout());
