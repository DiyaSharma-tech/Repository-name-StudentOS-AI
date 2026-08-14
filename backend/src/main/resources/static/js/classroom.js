if (!auth.requireAuthentication()) {
  // redirected to login
} else {
  loadClassroom();
}

function showLoading() {
  document.getElementById("state-loading").classList.remove("hidden");
  document.getElementById("state-error").classList.add("hidden");
  document.getElementById("classroom").classList.add("hidden");
}

function showError(message) {
  document.getElementById("state-loading").classList.add("hidden");
  document.getElementById("state-error").classList.remove("hidden");
  document.getElementById("classroom").classList.add("hidden");
  document.getElementById("error-message").textContent = message;
}

function showClassroom() {
  document.getElementById("state-loading").classList.add("hidden");
  document.getElementById("state-error").classList.add("hidden");
  document.getElementById("classroom").classList.remove("hidden");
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

async function loadClassroom() {
  showLoading();
  try {
    const [subjectsRes, progressRes, recRes] = await Promise.all([
      api.get("/api/classroom/subjects"),
      api.get("/api/classroom/progress"),
      api.get("/api/classroom/recommendation"),
    ]);
    renderProgress(progressRes.data);
    renderRecommendation(recRes.data);
    renderSubjects(subjectsRes.data);
    showClassroom();
  } catch (err) {
    showError(err.message || "Unable to load classroom.");
  }
}

function renderProgress(p) {
  document.getElementById("overall-pct").textContent = `${p.overallProgress}%`;
  document.getElementById("overall-bar").style.width = `${p.overallProgress}%`;
  document.getElementById("overall-detail").textContent =
    `${p.completedTopics} of ${p.totalTopics} topics completed across all subjects.`;
}

function renderRecommendation(rec) {
  const el = document.getElementById("recommendation-content");
  if (!rec || rec.topicId == null) {
    el.innerHTML = `<p class="empty-note">${escapeHtml(rec?.reason || "You are all caught up.")}</p>`;
    return;
  }
  el.innerHTML = `
    <div class="rec-box">
      <div class="rec-text">
        <div class="rec-subject">${escapeHtml(rec.subjectName)}</div>
        <div class="rec-title">${escapeHtml(rec.topicTitle)}</div>
        <p class="rec-reason">${escapeHtml(rec.reason)}</p>
      </div>
      <a class="complete-btn" style="text-decoration:none" href="/topic.html?id=${rec.topicId}">
        Continue Learning
      </a>
    </div>`;
}

function renderSubjects(subjects) {
  const el = document.getElementById("subjects-content");
  if (!subjects || subjects.length === 0) {
    el.innerHTML = `<p class="empty-note">No classroom subjects are currently available.</p>`;
    return;
  }
  el.innerHTML = `
    <div class="subject-grid">
      ${subjects.map((s) => `
        <a class="subject-card" href="/subject.html?id=${s.id}">
          <div class="subject-top">
            <span class="subject-icon">${escapeHtml(s.icon)}</span>
            <span class="subject-name">${escapeHtml(s.name)}</span>
            <span class="chip ${difficultyClass(s.difficulty)}">${escapeHtml(s.difficulty)}</span>
          </div>
          <p class="subject-desc">${escapeHtml(s.description)}</p>
          <div class="subject-meta">
            <span>${s.topicCount} Topics</span>
            <span>${s.completedTopics}/${s.topicCount} done</span>
          </div>
          <div class="progress-track">
            <div class="progress-fill" style="width: ${s.progressPercentage}%"></div>
          </div>
          <span class="open-btn">Continue Learning</span>
        </a>`).join("")}
    </div>`;
}

document.getElementById("retry-btn").addEventListener("click", loadClassroom);
document.getElementById("logout-btn").addEventListener("click", () => auth.logout());
