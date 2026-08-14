let projects = [];
let currentId = null;
let overview = null;
let aiSuggestedTasks = [];

if (!auth.requireAuthentication()) {
  // redirected
} else {
  init();
}

function escapeHtml(text) {
  return String(text ?? "").replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;");
}

function label(value) {
  return String(value || "").replaceAll("_", " ").toLowerCase().replace(/\b\w/g, (c) => c.toUpperCase());
}

function toast(message) {
  const el = document.getElementById("toast");
  el.textContent = message;
  el.classList.remove("hidden");
  setTimeout(() => el.classList.add("hidden"), 2600);
}

async function init() {
  document.getElementById("logout-btn").addEventListener("click", () => auth.logout());
  document.getElementById("project-select").addEventListener("change", (e) => selectProject(e.target.value));
  document.getElementById("create-workspace-project-btn").addEventListener("click", openProjectDialog);
  document.getElementById("empty-create-project-btn").addEventListener("click", openProjectDialog);
  document.getElementById("close-project-dialog-btn").addEventListener("click", () => document.getElementById("workspace-project-dialog").close());
  document.getElementById("workspace-project-form").addEventListener("submit", saveWorkspaceProject);
  document.querySelectorAll(".tab").forEach((btn) => btn.addEventListener("click", () => showTab(btn.dataset.tab)));
  await loadProjects();
}

async function loadProjects() {
  const res = await api.get("/api/projects");
  projects = res.data.projects || [];
  const select = document.getElementById("project-select");
  select.innerHTML = projects.map((p) => `<option value="${p.id}">${escapeHtml(p.title)}</option>`).join("");
  if (!projects.length) {
    document.getElementById("empty-state").classList.remove("hidden");
    document.getElementById("workspace").classList.add("hidden");
    return;
  }
  document.getElementById("empty-state").classList.add("hidden");
  document.getElementById("workspace").classList.remove("hidden");
  await selectProject(projects[0].id);
}

async function selectProject(id) {
  currentId = Number(id);
  document.getElementById("project-select").value = String(currentId);
  const res = await api.get(`/api/projects/${currentId}/workspace`);
  overview = res.data;
  renderOverview();
  await renderAllTabs();
}

function renderOverview() {
  const p = overview.project;
  const items = [
    ["Progress", `${overview.progress}%`],
    ["Health", label(overview.health)],
    ["Deadline", label(overview.deadlineStatus)],
    ["Tasks", `${overview.taskStats.completed}/${overview.taskStats.total}`],
    ["Tests", `${overview.testStats.passed}/${overview.testStats.total}`],
    ["Demo Readiness", `${overview.demoReadiness}/10`],
  ];
  document.getElementById("overview").innerHTML = `
    <article class="project-summary">
      <span class="kicker">${label(p.lifecycle)} · ${label(p.workspaceCategory)}</span>
      <h2>${escapeHtml(p.title)}</h2>
      <p>${escapeHtml(p.problem || p.description || "No objective has been described yet.")}</p>
      <div class="chips">${(p.technologies || []).map((t) => `<span>${escapeHtml(t)}</span>`).join("")}</div>
      ${p.hackathonMode ? `<div class="hackathon"><strong>Hackathon demo checklist</strong>${overview.demoChecklist.map((i) => `<small>${escapeHtml(i)}</small>`).join("")}</div>` : ""}
      <div class="actions">
        <button class="primary-btn" onclick="convertToPortfolio()">Convert to Portfolio</button>
        <button class="nav-btn" onclick="addToResume()">Add to Resume</button>
      </div>
    </article>
    ${items.map(([name, value]) => `<div class="metric"><strong>${escapeHtml(value)}</strong><span>${name}</span></div>`).join("")}`;
}

function openProjectDialog() {
  document.getElementById("workspace-project-form").reset();
  document.getElementById("workspace-project-dialog").showModal();
}

async function saveWorkspaceProject(event) {
  event.preventDefault();
  const body = {
    title: document.getElementById("workspace-project-title").value,
    description: document.getElementById("workspace-project-description").value,
    problem: document.getElementById("workspace-project-problem").value,
    solution: document.getElementById("workspace-project-solution").value,
    technologies: document.getElementById("workspace-project-technologies").value.split(",").map((v) => v.trim()).filter(Boolean),
    category: "FULL_STACK",
    workspaceCategory: "PERSONAL",
    lifecycle: "DEVELOPMENT",
    status: "IN_PROGRESS",
  };
  await api.post("/api/projects", body);
  document.getElementById("workspace-project-dialog").close();
  await loadProjects();
  toast("Project created.");
}

async function renderAllTabs() {
  await Promise.all([
    renderTasks(),
    renderMilestones(),
    renderRequirements(),
    renderFeatures(),
    renderTesting(),
    renderDeployment(),
    renderDocs(),
    renderTeam(),
  ]);
  renderAi();
}

function panelHeader(title, formHtml) {
  return `<div class="panel-head"><h2>${title}</h2></div>${formHtml}`;
}

async function renderTasks() {
  const res = await api.get(`/api/projects/${currentId}/tasks`);
  const items = res.data || [];
  document.getElementById("tab-tasks").innerHTML = panelHeader("Tasks", `
    <form class="inline-form" onsubmit="saveTask(event)">
      <input name="title" required placeholder="Task title" />
      <input name="description" placeholder="Description" />
      <select name="priority">${opts(["LOW","MEDIUM","HIGH","CRITICAL"], "MEDIUM")}</select>
      <input name="estimatedMinutes" type="number" min="5" max="600" placeholder="Minutes" />
      <button class="primary-btn">Add</button>
    </form>`) + list(items, taskRow);
}

function taskRow(t) {
  return `<div class="row"><div><strong>${escapeHtml(t.title)}</strong><span>${label(t.status)} · ${label(t.priority)}${t.estimatedMinutes ? ` · ${t.estimatedMinutes} min` : ""}</span></div><button class="nav-btn" onclick="completeTask(${t.id})">Complete</button></div>`;
}

async function renderMilestones() {
  const res = await api.get(`/api/projects/${currentId}/milestones`);
  document.getElementById("tab-milestones").innerHTML = panelHeader("Milestones", `
    <form class="inline-form" onsubmit="saveMilestone(event)">
      <input name="title" required placeholder="Milestone title" />
      <input name="description" placeholder="Description" />
      <input name="targetDate" type="date" />
      <button class="primary-btn">Add</button>
    </form>`) + list(res.data || [], (m) => `<div class="row"><div><strong>${escapeHtml(m.title)}</strong><span>${label(m.status)}${m.targetDate ? ` · ${m.targetDate}` : ""}</span></div><button class="nav-btn" onclick="completeMilestone(${m.id}, '${escapeHtml(m.title)}')">Complete</button></div>`);
}

async function renderRequirements() {
  const res = await api.get(`/api/projects/${currentId}/requirements`);
  document.getElementById("tab-requirements").innerHTML = simpleManager("Requirements", "saveRequirement", "Requirement title", res.data || [], (r) => `${label(r.status)} · ${label(r.priority)}`);
}

async function renderFeatures() {
  const res = await api.get(`/api/projects/${currentId}/features`);
  document.getElementById("tab-features").innerHTML = simpleManager("Features", "saveFeature", "Feature name", res.data || [], (f) => `${label(f.status)} · ${label(f.priority)}${f.estimatedEffort ? ` · ${escapeHtml(f.estimatedEffort)}` : ""}`);
}

async function renderTesting() {
  const res = await api.get(`/api/projects/${currentId}/tests`);
  document.getElementById("tab-testing").innerHTML = panelHeader("Testing Checklist", `
    <form class="inline-form" onsubmit="saveTest(event)">
      <input name="title" required placeholder="Test item" />
      <select name="category">${opts(["UNIT","INTEGRATION","API","SECURITY","E2E","PERFORMANCE","UI"], "UNIT")}</select>
      <select name="status">${opts(["TODO","PASS","FAIL","BLOCKED"], "TODO")}</select>
      <input name="notes" placeholder="Notes" />
      <button class="primary-btn">Add</button>
    </form>`) + list(res.data || [], (t) => `<div class="row"><div><strong>${escapeHtml(t.title)}</strong><span>${label(t.category)} · ${label(t.status)}</span></div></div>`);
}

async function renderDeployment() {
  const res = await api.get(`/api/projects/${currentId}/deployments`);
  document.getElementById("tab-deployment").innerHTML = panelHeader("Deployment", `
    <form class="inline-form" onsubmit="saveDeployment(event)">
      <select name="environment">${opts(["DEVELOPMENT","STAGING","PRODUCTION"], "PRODUCTION")}</select>
      <input name="platform" placeholder="Platform" />
      <input name="deploymentUrl" placeholder="https://..." />
      <select name="status">${opts(["NOT_DEPLOYED","DEPLOYING","DEPLOYED","FAILED"], "NOT_DEPLOYED")}</select>
      <button class="primary-btn">Save</button>
    </form>`) + list(res.data || [], (d) => `<div class="row"><div><strong>${label(d.environment)}</strong><span>${label(d.status)}${d.deploymentUrl ? ` · ${escapeHtml(d.deploymentUrl)}` : ""}</span></div></div>`);
}

async function renderDocs() {
  const res = await api.get(`/api/projects/${currentId}/documentation`);
  document.getElementById("tab-docs").innerHTML = panelHeader("Documentation", `
    <form class="doc-form" onsubmit="saveDoc(event)">
      <select name="section">${opts(["OVERVIEW","FEATURES","ARCHITECTURE","INSTALLATION","API","DATABASE","TESTING","DEPLOYMENT","FUTURE_SCOPE"], "OVERVIEW")}</select>
      <textarea name="content" required rows="5" placeholder="Write project documentation using only real project facts."></textarea>
      <button class="primary-btn">Save Section</button>
    </form>`) + list(res.data || [], (d) => `<details class="doc"><summary>${label(d.section)}</summary><pre>${escapeHtml(d.content)}</pre></details>`);
}

async function renderTeam() {
  const res = await api.get(`/api/projects/${currentId}/team`);
  document.getElementById("tab-team").innerHTML = panelHeader("Team", `
    <form class="inline-form" onsubmit="saveTeam(event)">
      <input name="memberUserId" type="number" required placeholder="Student user ID" />
      <select name="role">${opts(["ADMIN","DEVELOPER","DESIGNER","AI_ENGINEER","TESTER","DOCUMENTATION"], "DEVELOPER")}</select>
      <button class="primary-btn">Add Member</button>
    </form>`) + list(res.data || [], (m) => `<div class="row"><div><strong>User #${m.memberUserId}</strong><span>${label(m.role)}</span></div></div>`);
}

function renderAi() {
  document.getElementById("tab-ai").innerHTML = panelHeader("AI Planner", `
    <form class="doc-form" onsubmit="askAi(event)">
      <select name="mode">${opts(["PLAN","TASKS","ARCHITECTURE","DATABASE","API","TESTING","DEPLOYMENT","DOCUMENTATION"], "TASKS")}</select>
      <textarea name="question" rows="4" placeholder="Ask how to build, test, deploy or present this project."></textarea>
      <button class="primary-btn">Generate</button>
    </form>
    <div id="ai-answer" class="answer hidden"></div>`);
}

function opts(values, selected) {
  return values.map((v) => `<option value="${v}" ${v === selected ? "selected" : ""}>${label(v)}</option>`).join("");
}

function list(items, render) {
  return items.length ? `<div class="list">${items.map(render).join("")}</div>` : `<p class="muted empty-note">No records yet.</p>`;
}

function simpleManager(title, handler, placeholder, items, subline) {
  return panelHeader(title, `<form class="inline-form" onsubmit="${handler}(event)"><input name="title" required placeholder="${placeholder}" /><input name="description" placeholder="Description" /><select name="priority">${opts(["LOW","MEDIUM","HIGH","CRITICAL"], "MEDIUM")}</select><button class="primary-btn">Add</button></form>`) +
    list(items, (i) => `<div class="row"><div><strong>${escapeHtml(i.title || i.name)}</strong><span>${subline(i)}</span></div></div>`);
}

async function saveTask(e) {
  e.preventDefault();
  const f = new FormData(e.target);
  await api.post(`/api/projects/${currentId}/tasks`, { title: f.get("title"), description: f.get("description"), priority: f.get("priority"), estimatedMinutes: Number(f.get("estimatedMinutes") || 0) || null });
  await selectProject(currentId);
}

async function completeTask(id) {
  const task = (await api.get(`/api/projects/${currentId}/tasks`)).data.find((t) => t.id === id);
  await api.patch(`/api/projects/${currentId}/tasks/${id}`, { ...task, status: "COMPLETED" });
  await selectProject(currentId);
}

async function saveMilestone(e) {
  e.preventDefault();
  const f = new FormData(e.target);
  await api.post(`/api/projects/${currentId}/milestones`, { title: f.get("title"), description: f.get("description"), targetDate: f.get("targetDate") || null });
  await selectProject(currentId);
}

async function completeMilestone(id, title) {
  await api.patch(`/api/projects/${currentId}/milestones/${id}`, { title, status: "COMPLETED" });
  await selectProject(currentId);
}

async function saveRequirement(e) {
  e.preventDefault();
  const f = new FormData(e.target);
  await api.post(`/api/projects/${currentId}/requirements`, { title: f.get("title"), description: f.get("description"), priority: f.get("priority") });
  await renderRequirements();
}

async function saveFeature(e) {
  e.preventDefault();
  const f = new FormData(e.target);
  await api.post(`/api/projects/${currentId}/features`, { name: f.get("title"), description: f.get("description"), priority: f.get("priority") });
  await renderFeatures();
}

async function saveTest(e) {
  e.preventDefault();
  const f = new FormData(e.target);
  await api.post(`/api/projects/${currentId}/tests`, { title: f.get("title"), category: f.get("category"), status: f.get("status"), notes: f.get("notes") });
  await selectProject(currentId);
}

async function saveDeployment(e) {
  e.preventDefault();
  const f = new FormData(e.target);
  try {
    await api.post(`/api/projects/${currentId}/deployments`, { environment: f.get("environment"), platform: f.get("platform"), deploymentUrl: f.get("deploymentUrl"), status: f.get("status") });
    await selectProject(currentId);
  } catch (err) { toast(err.message); }
}

async function saveDoc(e) {
  e.preventDefault();
  const f = new FormData(e.target);
  await api.post(`/api/projects/${currentId}/documentation`, { section: f.get("section"), content: f.get("content") });
  await renderDocs();
}

async function saveTeam(e) {
  e.preventDefault();
  const f = new FormData(e.target);
  try {
    await api.post(`/api/projects/${currentId}/team`, { memberUserId: Number(f.get("memberUserId")), role: f.get("role") });
    await renderTeam();
  } catch (err) { toast(err.message); }
}

async function askAi(e) {
  e.preventDefault();
  const f = new FormData(e.target);
  const res = await api.post(`/api/projects/${currentId}/ai-plan`, { mode: f.get("mode"), question: f.get("question") });
  const el = document.getElementById("ai-answer");
  aiSuggestedTasks = res.data.suggestedTasks?.length ? res.data.suggestedTasks : fallbackSuggestedTasks();
  el.classList.remove("hidden");
  el.innerHTML = `<pre>${escapeHtml(res.data.answer)}</pre>${aiSuggestedTasks.length ? suggestedTasksPanel() : ""}`;
}

function fallbackSuggestedTasks() {
  return [
    { title: "Define MVP scope", description: "List must-have, should-have and nice-to-have features.", status: "TODO", priority: "HIGH", estimatedMinutes: 45 },
    { title: "Build core workflow", description: "Implement the smallest usable project flow.", status: "TODO", priority: "CRITICAL", estimatedMinutes: 120 },
    { title: "Add validation tests", description: "Cover project creation, tasks and workspace access.", status: "TODO", priority: "HIGH", estimatedMinutes: 90 },
  ];
}

function suggestedTasksPanel() {
  return `
    <div class="suggestion-panel">
      <div class="panel-head compact"><h3>Suggested Tasks</h3></div>
      <div class="list">
        ${aiSuggestedTasks.map((t, index) => `
          <label class="row selectable">
            <input type="checkbox" data-suggested-task="${index}" checked />
            <div>
              <strong>${escapeHtml(t.title)}</strong>
              <span>${label(t.priority)} · ${t.estimatedMinutes || 0} min</span>
            </div>
          </label>`).join("")}
      </div>
      <div class="actions">
        <button class="primary-btn" type="button" onclick="acceptSelectedAiTasks()">Accept Selected</button>
        <button class="nav-btn" type="button" onclick="rejectAiTasks()">Reject All</button>
      </div>
    </div>`;
}

async function acceptSelectedAiTasks() {
  const selected = Array.from(document.querySelectorAll("[data-suggested-task]:checked"))
    .map((input) => aiSuggestedTasks[Number(input.dataset.suggestedTask)])
    .filter(Boolean);
  if (!selected.length) {
    toast("Select at least one suggested task.");
    return;
  }
  await api.post(`/api/projects/${currentId}/ai-plan/tasks/accept`, { tasks: selected });
  aiSuggestedTasks = [];
  await selectProject(currentId);
  showTab("tasks");
  toast("Selected AI tasks added.");
}

function rejectAiTasks() {
  aiSuggestedTasks = [];
  const el = document.getElementById("ai-answer");
  el.innerHTML = `<p class="muted empty-note">AI task suggestions rejected. No workspace tasks were created.</p>`;
}

async function convertToPortfolio() {
  try {
    await api.post(`/api/projects/${currentId}/convert-to-portfolio`);
    await selectProject(currentId);
    toast("Project marked portfolio-ready.");
  } catch (err) { toast(err.message); }
}

async function addToResume() {
  await api.post(`/api/projects/${currentId}/add-to-resume`);
  await selectProject(currentId);
  toast("Project marked resume-ready.");
}

function showTab(name) {
  document.querySelectorAll(".tab").forEach((b) => b.classList.toggle("active", b.dataset.tab === name));
  document.querySelectorAll(".tab-panel").forEach((p) => p.classList.add("hidden"));
  document.getElementById(`tab-${name}`).classList.remove("hidden");
}
