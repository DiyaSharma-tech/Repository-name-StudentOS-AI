if (!auth.requireAuthentication()) {
  // redirected to login
} else {
  loadDashboard();
}

function showLoading() {
  document.getElementById("state-loading").classList.remove("hidden");
  document.getElementById("state-error").classList.add("hidden");
  document.getElementById("dashboard").classList.add("hidden");
}

function showError(message) {
  document.getElementById("state-loading").classList.add("hidden");
  document.getElementById("state-error").classList.remove("hidden");
  document.getElementById("dashboard").classList.add("hidden");
  document.getElementById("error-message").textContent = message;
}

function showDashboard() {
  document.getElementById("state-loading").classList.add("hidden");
  document.getElementById("state-error").classList.add("hidden");
  document.getElementById("dashboard").classList.remove("hidden");
}

async function loadDashboard() {
  showLoading();
  try {
    const res = await api.get("/api/dashboard");
    const data = res.data;
    renderStudent(data.student);
    loadPersonalization();
    renderResume(data.resume);
    renderLearning(data.learning);
    loadClassroomResume();
    renderCoding(data.coding);
    renderRoadmap(data.roadmap);
    renderPlacement(data.placement);
    renderAchievements(data.achievements);
    renderRecommendations(data.recommendations);
    renderTopOpportunities(data.topOpportunities);
    renderActivity(data.recentActivity);
    loadNotificationSummary();
    loadStudyPlan();
    loadCareerSummary();
    loadPortfolioSummary();
    loadMentorSummary();
    loadInterviewSummary();
    showDashboard();
  } catch (err) {
    showError(err.message);
  }
}

function loadPersonalization() {
  const el = document.getElementById("personalization-content");
  api.get("/api/personalization")
    .then((res) => renderPersonalization(res.data))
    .catch(() => {
      fallback(el, "Complete more StudentOS activity to generate your current focus.");
    });
}

function escapeHtml(text) {
  return String(text ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}

function fallback(el, message) {
  el.innerHTML = `<div class="section-fallback">${escapeHtml(message)}</div>`;
}

function progressBar(label, value, suffix = "%") {
  const v = Math.max(0, Math.min(100, Number(value) || 0));
  return `
    <div class="bar-label"><span>${escapeHtml(label)}</span><span class="val">${v}${suffix}</span></div>
    <div class="progress-track"><div class="progress-fill" style="width: ${v}%"></div></div>`;
}

function formatDate(iso) {
  if (!iso) return "";
  const d = new Date(iso);
  if (isNaN(d.getTime())) return "";
  return d.toLocaleDateString(undefined, { year: "numeric", month: "short", day: "numeric" });
}

function timeAgo(iso) {
  if (!iso) return "";
  const d = new Date(iso);
  if (isNaN(d.getTime())) return "";
  const diffMs = Date.now() - d.getTime();
  const mins = Math.floor(diffMs / 60000);
  if (mins < 1) return "just now";
  if (mins < 60) return `${mins}m ago`;
  const hours = Math.floor(mins / 60);
  if (hours < 24) return `${hours}h ago`;
  const days = Math.floor(hours / 24);
  if (days < 30) return `${days}d ago`;
  return formatDate(iso);
}

/* ---------- section renderers ---------- */

function renderStudent(s) {
  document.getElementById("student-title").textContent = `Hi, ${escapeHtml(s.name)}!`;
  const parts = [s.careerGoal, s.college, s.branch ? `Branch: ${s.branch}` : null, s.semester ? `Semester ${s.semester}` : null]
    .filter(Boolean);
  document.getElementById("student-subtitle").textContent = parts.join(" · ") || "Complete your AI identity to see tailored insights.";
  document.getElementById("student-company").textContent = s.dreamCompany ? `Dream company: ${s.dreamCompany}` : "";
}

function renderPersonalization(p) {
  const el = document.getElementById("personalization-content");
  if (!p || !p.currentFocus || !p.nextBestAction) {
    fallback(el, "Complete AI Identity and a few activities to unlock your personalized focus.");
    return;
  }
  const focus = p.currentFocus;
  const next = p.nextBestAction;
  const weak = (p.weakAreas || []).slice(0, 3);
  const strong = (p.strongAreas || []).slice(0, 3);
  const route = next.route || focus.route || "/recommendations.html";
  document.getElementById("focus-route").href = route;
  el.innerHTML = `
    <div class="focus-block">
      <div class="focus-kicker">${escapeHtml(focus.severity || "NEXT")}</div>
      <h3>${escapeHtml(focus.title || focus.area)}</h3>
      <p>${escapeHtml(focus.why || next.why || "Recommended from your current StudentOS activity.")}</p>
      <a class="focus-action" href="${escapeHtml(route)}">${escapeHtml(next.title)}</a>
      <p class="muted small">${escapeHtml(next.description || "")}</p>
    </div>
    <div class="insight-columns">
      <div>
        <div class="mini-title">Weak Areas</div>
        ${weak.length ? weak.map((w) => `
          <div class="mini-insight">
            <strong>${escapeHtml(w.area)}</strong>
            <span>${escapeHtml(w.recommendedAction || w.reason)}</span>
          </div>`).join("") : `<p class="muted small">No weak areas detected yet.</p>`}
      </div>
      <div>
        <div class="mini-title">Strengths</div>
        ${strong.length ? strong.map((s) => `
          <div class="mini-insight">
            <strong>${escapeHtml(s.area)}</strong>
            <span>${escapeHtml(s.reason)}</span>
          </div>`).join("") : `<p class="muted small">Strengths appear as you complete work.</p>`}
      </div>
    </div>`;
}

function renderResume(r) {
  const el = document.getElementById("resume-content");
  if (!r.available) {
    fallback(el, `No analyzed resume yet — build one to get an AI score and ATS tips. <a href="/resume.html">Open Resume Builder</a>`);
    return;
  }
  const missing = (r.missingSkills || []).map((s) => escapeHtml(s)).join(", ");
  el.innerHTML = `
    <div class="stat-row">
      <div class="stat"><span class="num">${r.score ?? "—"}</span><span class="label">AI Score</span></div>
      <div class="stat"><span class="num">${r.atsScore ?? "—"}</span><span class="label">ATS Score</span></div>
    </div>
    <p class="muted small">Status: ${escapeHtml(r.status || "—")}${missing ? `<br>Missing skills: ${missing}` : ""}</p>
    <p><a class="nav-btn" href="/resume-analysis.html">Improve Resume</a></p>`;
}

function renderLearning(l) {
  const el = document.getElementById("learning-content");
  if (l.totalTopics === 0) {
    fallback(el, "No subjects tracked yet. Your classroom progress will appear here.");
    return;
  }
  let html = `
    <div class="stat-row">
      <div class="stat"><span class="num">${l.overallProgress}%</span><span class="label">Overall</span></div>
      <div class="stat"><span class="num">${l.completedTopics}/${l.totalTopics}</span><span class="label">Topics</span></div>
    </div>
    <div class="dim-list">
      ${(l.subjects || []).map((s) => progressBar(s.name, s.progress)).join("")}
    </div>`;
  el.innerHTML = html;
}

function renderCoding(c) {
  const el = document.getElementById("coding-content");
  if (c.problemsSolved === 0 && c.problemsAttempted === 0 && c.xp === 0) {
    fallback(el, "No coding activity yet — solve your first problem to earn XP.");
    return;
  }
  el.innerHTML = `
    <div class="stat-row">
      <div class="stat"><span class="num">${c.problemsSolved}</span><span class="label">Solved</span></div>
      <div class="stat"><span class="num">${c.problemsAttempted}</span><span class="label">Attempted</span></div>
      <div class="stat"><span class="num">${c.xp}</span><span class="label">XP</span></div>
      <div class="stat"><span class="num">${c.level}</span><span class="label">Level</span></div>
      <div class="stat"><span class="num">${c.currentStreak}🔥</span><span class="label">Streak</span></div>
    </div>`;
}

function renderRoadmap(r) {
  const el = document.getElementById("roadmap-content");
  if (!r.hasRoadmap) {
    fallback(el, "No roadmap yet — create one to get a step-by-step learning plan.");
    return;
  }
  let html = `
    <div class="bar-label"><span>${escapeHtml(r.roadmapName)}</span><span class="val">${r.overallProgress}%</span></div>
    <div class="progress-track"><div class="progress-fill" style="width: ${r.overallProgress}%"></div></div>
    <div class="milestone-line">
      <span>${r.completedMilestones}/${r.totalMilestones} milestones done</span>
    </div>`;
  if (r.currentMilestone) {
    html += `
      <div class="milestone-line">
        <span>Now: <strong>${escapeHtml(r.currentMilestone.title)}</strong></span>
        <span class="tag in-progress">In progress</span>
      </div>`;
  }
  if (r.nextMilestone) {
    html += `
      <div class="milestone-line">
        <span>Next: <strong>${escapeHtml(r.nextMilestone.title)}</strong></span>
        <span class="tag pending">Upcoming</span>
      </div>`;
  }
  el.innerHTML = html;
}

function renderPlacement(p) {
  const el = document.getElementById("placement-content");
  if (!p.available) {
    fallback(el, "Placement readiness will be calculated once your profile, resume and progress data are in.");
    return;
  }
  const dims = [
    ["Overall", p.overall],
    ["DSA", p.dsa],
    ["Core CS", p.coreCs],
    ["Resume", p.resumeScore],
    ["Interview", p.interview],
    ["Communication", p.communication],
  ];
  el.innerHTML = `<div class="dim-list">${dims.map(([name, val]) => progressBar(name, val)).join("")}</div>`;
}

function renderAchievements(list) {
  const el = document.getElementById("achievements-content");
  if (!list || list.length === 0) {
    fallback(el, "No achievements unlocked yet — keep learning to earn your first badge.");
    return;
  }
  el.innerHTML = `
    <div class="ach-grid">
      ${list.map((a) => `
        <div class="ach-card">
          <div class="icon">${escapeHtml(a.icon)}</div>
          <div class="name">${escapeHtml(a.title)}</div>
          <div class="desc">${escapeHtml(a.description)}</div>
          <div class="date">Unlocked ${formatDate(a.unlockedAt)}</div>
        </div>`).join("")}
    </div>`;
}

function renderRecommendations(list) {
  const el = document.getElementById("recommendations-content");
  if (!list || list.length === 0) {
    fallback(el, "You are all caught up — no recommendations right now.");
    return;
  }
  el.innerHTML = `
    <div class="rec-list">
      ${list.map((r) => `
        <div class="rec-card">
          <div class="rec-type">${escapeHtml(r.type)}</div>
          <div class="rec-title">${escapeHtml(r.title)}</div>
          <div class="rec-desc">${escapeHtml(r.description)}</div>
        </div>`).join("")}
    </div>`;
}

function renderTopOpportunities(list) {
  const el = document.getElementById("opportunities-content");
  if (!list || list.length === 0) {
    fallback(el, `No active opportunity recommendations yet. <a href="/opportunities.html">Browse opportunities</a>`);
    return;
  }
  el.innerHTML = `
    <div class="rec-list">
      ${list.map((r) => {
        const o = r.opportunity;
        const reason = (r.reasons || []).slice(0, 2).join(" · ");
        return `
          <div class="rec-card">
            <div class="rec-type">${escapeHtml(o.type)} · ${o.matchScore ?? "—"}% match</div>
            <div class="rec-title"><a href="/opportunity-details.html?id=${o.id}">${escapeHtml(o.title)}</a></div>
            <div class="rec-desc">${escapeHtml(o.companyName || "Open opportunity")}${reason ? ` — ${escapeHtml(reason)}` : ""}</div>
          </div>`;
      }).join("")}
    </div>`;
}

function renderActivity(list) {
  const el = document.getElementById("activity-content");
  if (!list || list.length === 0) {
    fallback(el, "No recent activity yet.");
    return;
  }
  el.innerHTML = `
    <div class="activity-list">
      ${list.map((a) => `
        <div class="activity-item">
          <span>${escapeHtml(a.description)}</span>
          <span class="time">${timeAgo(a.createdAt)}</span>
        </div>`).join("")}
    </div>`;
}

function loadNotificationSummary() {
  const content = document.getElementById("notifications-content");
  const badge = document.getElementById("notification-badge");
  Promise.all([
    api.get("/api/notifications/unread-count"),
    api.get("/api/notifications?unreadOnly=false&page=0&size=5"),
  ])
    .then(([countRes, listRes]) => {
      const count = Number(countRes.data?.count ?? 0);
      badge.textContent = count > 99 ? "99+" : String(count);
      badge.classList.toggle("hidden", count <= 0);

      const items = listRes.data?.content || [];
      if (items.length === 0) {
        fallback(content, "No notifications right now.");
        return;
      }
      content.innerHTML = `
        <div class="notification-list">
          ${items.map((n) => `
            <a class="notification-row ${n.isRead ? "" : "unread"}" href="${escapeHtml(n.actionUrl || "/notifications.html")}">
              <span>
                <strong>${escapeHtml(n.title)}</strong>
                <small>${escapeHtml(n.message)}</small>
              </span>
              <em>${timeAgo(n.createdAt)}</em>
            </a>`).join("")}
        </div>`;
    })
    .catch(() => {
      badge.classList.add("hidden");
      fallback(content, "Notifications are unavailable right now.");
    });
}

function loadStudyPlan() {
  const el = document.getElementById("study-plan-content");
  api.get("/api/study-plan/today")
    .then((res) => renderStudyPlan(res.data))
    .catch(() => fallback(el, "Your study plan is unavailable right now."));
}

function loadCareerSummary() {
  const el = document.getElementById("career-content");
  api.get("/api/career")
    .then((res) => {
      const data = res.data;
      if (!data || !data.nextBestAction) {
        fallback(el, "Career insights appear after you complete your profile, resume or practice activity.");
        return;
      }
      const readiness = data.readiness || {};
      const action = data.nextBestAction;
      const overall = readiness.overall == null ? "Not enough data" : `${readiness.overall}%`;
      const state = readiness.state || "NOT_READY";
      el.innerHTML = `
        <div class="career-summary">
          <div>
            <span class="career-kicker">${escapeHtml(data.profile?.targetRole || "Target role not set")}</span>
            <strong>${escapeHtml(overall)}</strong>
            <small>${escapeHtml(state.replaceAll("_", " "))} · ${escapeHtml(readiness.weakestArea || "PROFILE")}</small>
          </div>
          <a class="focus-action" href="${escapeHtml(action.route || "/career-copilot.html")}">${escapeHtml(action.title)}</a>
        </div>
        <p class="muted small">${escapeHtml(action.reason || "Career guidance is based on your StudentOS activity.")}</p>`;
    })
    .catch(() => {
      fallback(el, "Career Copilot is unavailable right now.");
    });
}

function loadPortfolioSummary() {
  const el = document.getElementById("portfolio-content");
  api.get("/api/projects")
    .then((res) => {
      const summary = res.data?.summary;
      if (!summary || summary.totalProjects === 0) {
        fallback(el, `Build your first project portfolio. <a href="/portfolio.html">Add Project</a>`);
        return;
      }
      el.innerHTML = `
        <div class="stat-row">
          <div class="stat"><span class="num">${summary.totalProjects}</span><span class="label">Projects</span></div>
          <div class="stat"><span class="num">${summary.completedProjects}</span><span class="label">Complete</span></div>
          <div class="stat"><span class="num">${summary.featuredProjects}</span><span class="label">Featured</span></div>
        </div>
        <p class="muted small">${escapeHtml(summary.insight || "")}</p>`;
    })
    .catch(() => fallback(el, "Portfolio summary is unavailable right now."));
}

function renderStudyPlan(plan) {
  const el = document.getElementById("study-plan-content");
  if (!plan || !plan.tasks || plan.tasks.length === 0) {
    fallback(el, "No study tasks are scheduled yet.");
    return;
  }
  const completed = plan.completedTasks || 0;
  const total = plan.totalTasks || plan.tasks.length;
  const plannedMinutes = plan.plannedMinutes || 0;
  const completedMinutes = plan.completedMinutes || 0;
  const percent = total === 0 ? 0 : Math.round((completed * 100) / total);
  el.innerHTML = `
    <div class="study-summary">
      <div>${progressBar(`${completed}/${total} tasks`, percent)}</div>
      <div class="study-time"><strong>${completedMinutes}</strong> / ${plannedMinutes} planned minutes</div>
    </div>
    <p class="muted small">${escapeHtml(plan.strategy || "")}</p>
    <div class="study-task-list">
      ${plan.tasks.map(renderStudyTask).join("")}
    </div>`;
}

function renderStudyTask(task) {
  const priorityClass = `priority-${String(task.priority || "MEDIUM").toLowerCase()}`;
  const done = task.status === "COMPLETED";
  const blocked = task.status === "SKIPPED";
  return `
    <div class="study-task ${done ? "done" : ""}">
      <div class="study-task-main">
        <div class="study-task-top">
          <span class="study-type">${escapeHtml(task.type)}</span>
          <span class="study-priority ${priorityClass}">${escapeHtml(task.priority)}</span>
          <span class="study-minutes">${task.estimatedMinutes} min</span>
        </div>
        <h3>${escapeHtml(task.title)}</h3>
        <p>${escapeHtml(task.description)}</p>
        ${task.reason ? `<small>${escapeHtml(task.reason)}</small>` : ""}
        <div class="study-source">${escapeHtml(task.source)} · ${escapeHtml(task.status)}</div>
      </div>
      <div class="study-actions">
        ${task.actionUrl ? `<a class="nav-btn" href="${escapeHtml(task.actionUrl)}">View</a>` : ""}
        ${!done && !blocked ? `<button class="nav-btn" onclick="startStudyTask(${task.id})">Start</button>` : ""}
        ${!done && !blocked ? `<button class="nav-btn" onclick="completeStudyTask(${task.id})">Complete</button>` : ""}
        ${!done && !blocked ? `<button class="nav-btn" onclick="skipStudyTask(${task.id})">Skip</button>` : ""}
      </div>
    </div>`;
}

async function startStudyTask(id) {
  await api.post(`/api/study-plan/tasks/${id}/start`);
  loadStudyPlan();
}

async function completeStudyTask(id) {
  await api.post(`/api/study-plan/tasks/${id}/complete`);
  loadStudyPlan();
  loadNotificationSummary();
}

async function skipStudyTask(id) {
  await api.post(`/api/study-plan/tasks/${id}/skip`, { reason: "Skipped from dashboard" });
  loadStudyPlan();
}

function loadMentorSummary() {
  const el = document.getElementById("mentor-content");
  api.get("/api/ai/mentor/recommendations")
    .then((res) => {
      const list = res.data || [];
      if (list.length === 0) {
        fallback(el, "No recommendations right now. Ask your AI Mentor for personalized advice anytime.");
        return;
      }
      const top = list[0];
      el.innerHTML = `
        <div class="rec-list">
          <div class="rec-card">
            <div class="rec-type">${escapeHtml(top.type)}</div>
            <div class="rec-title">${escapeHtml(top.title)}</div>
            <div class="rec-desc">${escapeHtml(top.description)}</div>
          </div>
        </div>`;
    })
    .catch(() => {
      fallback(el, "Your AI Mentor is ready when you are. Ask anything about your studies, coding or placements.");
    });
}

function loadInterviewSummary() {
  const el = document.getElementById("interview-content");
  api.get("/api/interviews/analytics")
    .then((res) => {
      const data = res.data;
      if (!data || data.interviewCount === 0) {
        fallback(el, "No mock interviews yet. Start one to build your interview readiness and get AI feedback on every answer.");
        return;
      }
      const dims = [
        ["Average", data.averageScore],
        ["Latest", data.latestScore],
        ["Highest", data.highestScore],
        ["Readiness", data.averageReadiness],
      ];
      el.innerHTML = `
        <div class="dim-list">${dims.map(([name, val]) => progressBar(name, val)).join("")}</div>
        <p class="muted small" style="margin-top: 8px;">${escapeHtml(data.summaryNote || "")}</p>`;
    })
    .catch(() => {
      fallback(el, "Mock interview analytics are unavailable right now. Check back after your next practice session.");
    });
}

document.getElementById("retry-btn").addEventListener("click", loadDashboard);

document.getElementById("refresh-btn").addEventListener("click", loadDashboard);

document.getElementById("study-plan-regenerate").addEventListener("click", async () => {
  await api.post("/api/study-plan/generate");
  loadStudyPlan();
  loadNotificationSummary();
});

document.getElementById("logout-btn").addEventListener("click", () => {
  auth.logout();
});

setInterval(loadNotificationSummary, 60000);

function loadClassroomResume() {
  const el = document.getElementById("continue-learning-content");
  api.get("/api/classroom/recommendation")
    .then((res) => {
      const rec = res.data;
      if (!rec || rec.topicId == null) {
        fallback(el, rec?.reason || "Open your classroom to start learning.");
        return;
      }
      const topicId = Number(rec.topicId);
      if (!Number.isSafeInteger(topicId) || topicId <= 0) {
        fallback(el, "Your next topic is unavailable. Open Classroom to continue.");
        return;
      }
      el.innerHTML = `
        <div class="focus-block">
          <div class="focus-kicker">${escapeHtml(rec.subjectName || "Your classroom")}</div>
          <h3>${escapeHtml(rec.topicTitle || "Continue your topic")}</h3>
          <p>${escapeHtml(rec.reason || "Pick up where you left off.")}</p>
          <a class="focus-action" href="/topic.html?id=${topicId}">Continue Learning</a>
        </div>`;
    })
    .catch(() => fallback(el, "Learning resume is unavailable right now. Open Classroom to find your next topic."));
}
