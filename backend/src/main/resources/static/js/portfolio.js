const categories = ["WEB_DEVELOPMENT","MOBILE_DEVELOPMENT","AI_ML","DATA_SCIENCE","BACKEND","FRONTEND","FULL_STACK","CYBERSECURITY","CLOUD","DEVOPS","ACADEMIC","HACKATHON","OPEN_SOURCE","OTHER"];
const statuses = ["PLANNED","IN_PROGRESS","COMPLETED","ARCHIVED"];
let projects = [];

if (!auth.requireAuthentication()) {
  // redirected to login
} else {
  initPortfolio();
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

function initPortfolio() {
  fillSelect("project-category", categories);
  fillSelect("project-status", statuses);
  fillSelect("category-filter", categories, true);
  fillSelect("status-filter", statuses, true);
  bindEvents();
  loadProjects();
  loadGithubStatus();
}

function fillSelect(id, values, keepFirst = false) {
  const el = document.getElementById(id);
  const first = keepFirst ? el.innerHTML : "";
  el.innerHTML = first + values.map((v) => `<option value="${v}">${label(v)}</option>`).join("");
}

function bindEvents() {
  document.getElementById("logout-btn").addEventListener("click", () => auth.logout());
  document.getElementById("add-project-btn").addEventListener("click", () => openForm());
  document.getElementById("close-dialog-btn").addEventListener("click", () => document.getElementById("project-dialog").close());
  document.getElementById("filter-btn").addEventListener("click", loadProjects);
  document.getElementById("clear-btn").addEventListener("click", () => {
    document.getElementById("search-input").value = "";
    document.getElementById("technology-filter").value = "";
    document.getElementById("category-filter").value = "";
    document.getElementById("status-filter").value = "";
    loadProjects();
  });
  document.getElementById("open-github-btn").addEventListener("click", () => document.getElementById("github-panel").classList.toggle("hidden"));
  document.getElementById("load-repos-btn").addEventListener("click", loadRepositories);
  document.getElementById("project-form").addEventListener("submit", saveProject);
  document.getElementById("import-form").addEventListener("submit", importRepository);
}

async function loadProjects() {
  const params = new URLSearchParams();
  const q = document.getElementById("search-input").value.trim();
  const technology = document.getElementById("technology-filter").value;
  const category = document.getElementById("category-filter").value;
  const status = document.getElementById("status-filter").value;
  if (q) params.set("q", q);
  if (technology) params.set("technology", technology);
  if (category) params.set("category", category);
  if (status) params.set("status", status);
  const res = await api.get(`/api/projects${params.toString() ? `?${params}` : ""}`);
  projects = res.data.projects || [];
  renderSummary(res.data.summary);
  renderProjects(projects);
}

function renderSummary(summary) {
  document.getElementById("portfolio-insight").textContent = summary?.insight || "Build your first project portfolio.";
  const cards = [
    ["Total Projects", summary?.totalProjects ?? 0],
    ["Completed", summary?.completedProjects ?? 0],
    ["In Progress", summary?.inProgressProjects ?? 0],
    ["GitHub Connected", summary?.githubConnectedProjects ?? 0],
    ["Featured", summary?.featuredProjects ?? 0],
    ["Completeness", summary?.portfolioCompleteness == null ? "--" : `${summary.portfolioCompleteness}%`],
  ];
  document.getElementById("summary-grid").innerHTML = cards.map(([name, value]) => `<div class="summary-card"><strong>${value}</strong><span>${name}</span></div>`).join("");
  const techs = summary?.topTechnologies || [];
  const filter = document.getElementById("technology-filter");
  const current = filter.value;
  filter.innerHTML = `<option value="">All technologies</option>${techs.map((t) => `<option value="${escapeHtml(t)}">${escapeHtml(t)}</option>`).join("")}`;
  filter.value = current;
}

function renderProjects(list) {
  const el = document.getElementById("project-list");
  if (!list.length) {
    el.innerHTML = `<div class="empty"><h2>Build your first project portfolio.</h2><p>Add Project or import a public GitHub repository.</p></div>`;
    return;
  }
  el.innerHTML = list.map((p) => `
    <article class="project-card">
      <div class="project-top">
        <div>
          <span class="kicker">${label(p.category)} · ${label(p.status)}</span>
          <h2>${escapeHtml(p.title)}</h2>
        </div>
        ${p.featured ? `<span class="featured">Featured</span>` : ""}
      </div>
      <p>${escapeHtml(p.description || "No description yet.")}</p>
      <div class="chips">${(p.technologies || []).map((t) => `<span>${escapeHtml(t)}</span>`).join("")}</div>
      <div class="score-line"><strong>${p.completeness?.score ?? "--"}%</strong><span>Project completeness</span></div>
      <div class="links">
        ${p.githubUrl ? `<a href="${escapeHtml(p.githubUrl)}" target="_blank" rel="noopener">GitHub</a>` : ""}
        ${p.liveUrl ? `<a href="${escapeHtml(p.liveUrl)}" target="_blank" rel="noopener">Live Demo</a>` : ""}
      </div>
      <details>
        <summary>Details and insights</summary>
        ${section("Problem", p.problem)}
        ${section("Solution", p.solution)}
        ${section("Outcome", p.outcome)}
        ${section("Role", p.role)}
        ${p.github?.primaryLanguage ? `<p class="muted">Repository language distribution source: GitHub primary language is ${escapeHtml(p.github.primaryLanguage)}.</p>` : ""}
        ${p.lastAnalysis ? `<pre>${escapeHtml(p.lastAnalysis)}</pre>` : ""}
      </details>
      <div class="actions">
        <button class="nav-btn" onclick="openForm(${p.id})">Edit</button>
        <button class="nav-btn" onclick="toggleFeatured(${p.id}, ${!p.featured})">${p.featured ? "Unfeature" : "Feature"}</button>
        <button class="nav-btn" onclick="analyze(${p.id})">Analyze</button>
        ${p.github?.owner ? `<button class="nav-btn" onclick="refreshGithub(${p.id})">Refresh GitHub</button>` : ""}
        <button class="danger-btn" onclick="deleteProject(${p.id})">Delete</button>
      </div>
    </article>`).join("");
}

function section(title, value) {
  return value ? `<h3>${title}</h3><p>${escapeHtml(value)}</p>` : "";
}

function openForm(id) {
  const p = id ? projects.find((item) => item.id === id) : null;
  document.getElementById("dialog-title").textContent = p ? "Edit Project" : "Add Project";
  document.getElementById("project-id").value = p?.id || "";
  document.getElementById("project-title").value = p?.title || "";
  document.getElementById("project-description").value = p?.description || "";
  document.getElementById("project-problem").value = p?.problem || "";
  document.getElementById("project-solution").value = p?.solution || "";
  document.getElementById("project-outcome").value = p?.outcome || "";
  document.getElementById("project-technologies").value = (p?.technologies || []).join(", ");
  document.getElementById("project-category").value = p?.category || "OTHER";
  document.getElementById("project-status").value = p?.status || "IN_PROGRESS";
  document.getElementById("project-role").value = p?.role || "";
  document.getElementById("project-github").value = p?.githubUrl || "";
  document.getElementById("project-live").value = p?.liveUrl || "";
  document.getElementById("project-start").value = p?.startDate || "";
  document.getElementById("project-end").value = p?.endDate || "";
  document.getElementById("project-featured").checked = Boolean(p?.featured);
  document.getElementById("project-resume").checked = Boolean(p?.resumeSelected);
  document.getElementById("project-dialog").showModal();
}

async function saveProject(event) {
  event.preventDefault();
  const id = document.getElementById("project-id").value;
  const body = {
    title: document.getElementById("project-title").value,
    description: document.getElementById("project-description").value,
    problem: document.getElementById("project-problem").value,
    solution: document.getElementById("project-solution").value,
    outcome: document.getElementById("project-outcome").value,
    technologies: document.getElementById("project-technologies").value.split(",").map((v) => v.trim()).filter(Boolean),
    category: document.getElementById("project-category").value,
    status: document.getElementById("project-status").value,
    role: document.getElementById("project-role").value,
    githubUrl: document.getElementById("project-github").value,
    liveUrl: document.getElementById("project-live").value,
    startDate: document.getElementById("project-start").value || null,
    endDate: document.getElementById("project-end").value || null,
    featured: document.getElementById("project-featured").checked,
    resumeSelected: document.getElementById("project-resume").checked,
  };
  try {
    if (id) await api.patch(`/api/projects/${id}`, body);
    else await api.post("/api/projects", body);
    document.getElementById("project-dialog").close();
    await loadProjects();
    toast("Project saved.");
  } catch (err) {
    toast(err.message);
  }
}

async function toggleFeatured(id, value) {
  await api.post(`/api/projects/${id}/featured?value=${value}`);
  await loadProjects();
}

async function analyze(id) {
  await api.post(`/api/projects/${id}/analyze`);
  await loadProjects();
  toast("Project analysis updated.");
}

async function refreshGithub(id) {
  try {
    await api.post(`/api/projects/${id}/github/refresh`);
    await loadProjects();
    toast("GitHub metadata refreshed.");
  } catch (err) {
    toast(err.message);
  }
}

async function deleteProject(id) {
  if (!confirm("Delete this project?")) return;
  await api.delete(`/api/projects/${id}`);
  await loadProjects();
}

async function loadGithubStatus() {
  const res = await api.get("/api/projects/github/status");
  document.getElementById("github-status").textContent = res.data.message;
}

async function loadRepositories() {
  const el = document.getElementById("repo-list");
  el.innerHTML = `<p class="muted">Loading repositories...</p>`;
  try {
    const res = await api.get("/api/projects/github/repositories");
    const repos = res.data || [];
    el.innerHTML = repos.length ? repos.map((r) => `
      <div class="repo-row">
        <div><strong>${escapeHtml(r.fullName)}</strong><span>${escapeHtml(r.description || "No description")}</span></div>
        <button class="nav-btn" onclick="importUrl('${escapeHtml(r.htmlUrl)}')">Import</button>
      </div>`).join("") : `<p class="muted">No public repositories found.</p>`;
  } catch (err) {
    el.innerHTML = `<p class="muted">${escapeHtml(err.message)}</p>`;
  }
}

async function importRepository(event) {
  event.preventDefault();
  await importUrl(document.getElementById("github-url-input").value);
}

async function importUrl(url) {
  try {
    await api.post("/api/projects/github/import", { githubUrl: url });
    document.getElementById("github-url-input").value = "";
    await loadProjects();
    toast("Repository imported.");
  } catch (err) {
    toast(err.message);
  }
}
