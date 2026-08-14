/* Resume builder: dynamic sections, profile prefill, save, preview + print. */

const SKILL_CATEGORIES = [
  "PROGRAMMING", "DATABASE", "FRAMEWORK", "TOOLS", "CLOUD", "AI_ML", "SOFT_SKILL", "OTHER",
];

let resumeId = null;
let prefilled = false;

const state = {
  education: [],
  skills: [],
  projects: [],
  experience: [],
  certifications: [],
  achievements: [],
};

/* ---------- rendering ---------- */

function renderList(key, itemTemplate) {
  const container = document.getElementById(`${key}-list`);
  container.innerHTML = state[key].map((item, index) => itemTemplate(item, index)).join("");
}

function bindRemove(key) {
  const list = document.getElementById(`${key}-list`);
  list.querySelectorAll("[data-remove]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state[key].splice(Number(btn.dataset.remove), 1);
      renderAll();
    });
  });
}

function renderAll() {
  renderEducation();
  renderSkills();
  renderProjects();
  renderExperience();
  renderCertifications();
  renderAchievements();
}

function renderEducation() {
  renderList("education", (e, i) => `
    <div class="entry">
      <div class="form-grid">
        <label>Institution *<input data-field="institution" data-index="${i}" type="text" value="${escapeHtml(e.institution)}" /></label>
        <label>Degree<input data-field="degree" data-index="${i}" type="text" value="${escapeHtml(e.degree || "")}" /></label>
        <label>Field of Study<input data-field="fieldOfStudy" data-index="${i}" type="text" value="${escapeHtml(e.fieldOfStudy || "")}" /></label>
        <label>Start (YYYY-MM-DD)<input data-field="startDate" data-index="${i}" type="date" value="${escapeHtml(e.startDate || "")}" /></label>
        <label>End (YYYY-MM-DD)<input data-field="endDate" data-index="${i}" type="date" value="${escapeHtml(e.endDate || "")}" /></label>
        <label>Grade / CGPA<input data-field="grade" data-index="${i}" type="text" value="${escapeHtml(e.grade || "")}" /></label>
      </div>
      <label class="full">Description<textarea data-field="description" data-index="${i}" rows="2" maxlength="5000">${escapeHtml(e.description || "")}</textarea></label>
      <button class="btn btn-danger" data-remove="${i}">Remove</button>
    </div>`);
  bindRemove("education");
}

function renderSkills() {
  renderList("skills", (s, i) => `
    <div class="entry inline">
      <label>Skill *<input data-field="skillName" data-index="${i}" type="text" value="${escapeHtml(s.skillName)}" /></label>
      <label>Category<select data-field="category" data-index="${i}">
        ${SKILL_CATEGORIES.map((c) => `<option value="${c}" ${s.category === c ? "selected" : ""}>${c}</option>`).join("")}
      </select></label>
      <label>Proficiency<select data-field="proficiency" data-index="${i}">
        ${[100, 90, 80, 70, 60, 50, 40, 30, 20].map((p) => `<option value="${p}" ${Number(s.proficiency) === p ? "selected" : ""}>${p}%</option>`).join("")}
      </select></label>
      <button class="btn btn-danger" data-remove="${i}">Remove</button>
    </div>`);
  bindRemove("skills");
}

function renderProjects() {
  renderList("projects", (p, i) => `
    <div class="entry">
      <div class="form-grid">
        <label>Project Name *<input data-field="name" data-index="${i}" type="text" value="${escapeHtml(p.name)}" /></label>
        <label>Technologies (comma separated)<input data-field="technologies" data-index="${i}" type="text" value="${escapeHtml((p.technologies || []).join(", "))}" /></label>
        <label>GitHub URL<input data-field="githubUrl" data-index="${i}" type="url" value="${escapeHtml(p.githubUrl || "")}" /></label>
        <label>Live URL<input data-field="liveUrl" data-index="${i}" type="url" value="${escapeHtml(p.liveUrl || "")}" /></label>
        <label>Start (YYYY-MM-DD)<input data-field="startDate" data-index="${i}" type="date" value="${escapeHtml(p.startDate || "")}" /></label>
        <label>End (YYYY-MM-DD)<input data-field="endDate" data-index="${i}" type="date" value="${escapeHtml(p.endDate || "")}" /></label>
      </div>
      <label class="full">Description (quantify outcomes, e.g. "reduced API response time by 30%")<textarea data-field="description" data-index="${i}" rows="3" maxlength="5000">${escapeHtml(p.description || "")}</textarea></label>
      <button class="btn btn-danger" data-remove="${i}">Remove</button>
    </div>`);
  bindRemove("projects");
}

function renderExperience() {
  renderList("experience", (x, i) => `
    <div class="entry">
      <div class="form-grid">
        <label>Company *<input data-field="company" data-index="${i}" type="text" value="${escapeHtml(x.company)}" /></label>
        <label>Role *<input data-field="role" data-index="${i}" type="text" value="${escapeHtml(x.role)}" /></label>
        <label>Location<input data-field="location" data-index="${i}" type="text" value="${escapeHtml(x.location || "")}" /></label>
        <label>Start (YYYY-MM-DD)<input data-field="startDate" data-index="${i}" type="date" value="${escapeHtml(x.startDate || "")}" /></label>
        <label>End (YYYY-MM-DD)<input data-field="endDate" data-index="${i}" type="date" value="${escapeHtml(x.endDate || "")}" /></label>
        <label class="check"><input data-field="currentlyWorking" data-index="${i}" type="checkbox" ${x.currentlyWorking ? "checked" : ""} /> Currently working here</label>
      </div>
      <label class="full">Description<textarea data-field="description" data-index="${i}" rows="3" maxlength="5000">${escapeHtml(x.description || "")}</textarea></label>
      <button class="btn btn-danger" data-remove="${i}">Remove</button>
    </div>`);
  bindRemove("experience");
}

function renderCertifications() {
  renderList("certifications", (c, i) => `
    <div class="entry">
      <div class="form-grid">
        <label>Certification Name *<input data-field="name" data-index="${i}" type="text" value="${escapeHtml(c.name)}" /></label>
        <label>Issuer<input data-field="issuer" data-index="${i}" type="text" value="${escapeHtml(c.issuer || "")}" /></label>
        <label>Issue Date (YYYY-MM-DD)<input data-field="issueDate" data-index="${i}" type="date" value="${escapeHtml(c.issueDate || "")}" /></label>
        <label>Credential URL<input data-field="credentialUrl" data-index="${i}" type="url" value="${escapeHtml(c.credentialUrl || "")}" /></label>
      </div>
      <button class="btn btn-danger" data-remove="${i}">Remove</button>
    </div>`);
  bindRemove("certifications");
}

function renderAchievements() {
  renderList("achievements", (a, i) => `
    <div class="entry">
      <div class="form-grid">
        <label>Achievement Title *<input data-field="title" data-index="${i}" type="text" value="${escapeHtml(a.title)}" /></label>
        <label>Date (YYYY-MM-DD)<input data-field="date" data-index="${i}" type="date" value="${escapeHtml(a.date || "")}" /></label>
      </div>
      <label class="full">Description<textarea data-field="description" data-index="${i}" rows="2" maxlength="5000">${escapeHtml(a.description || "")}</textarea></label>
      <button class="btn btn-danger" data-remove="${i}">Remove</button>
    </div>`);
  bindRemove("achievements");
}

/* ---------- data collection ---------- */

function collect() {
  const get = (id) => document.getElementById(id).value.trim();
  const body = {
    title: get("f-title"),
    fullName: get("f-name"),
    email: get("f-email"),
    phone: get("f-phone"),
    location: get("f-location"),
    summary: get("f-summary"),
    careerObjective: get("f-objective"),
    githubUrl: get("f-github"),
    linkedinUrl: get("f-linkedin"),
    portfolioUrl: get("f-portfolio"),
  };
  const collectList = (key) => state[key].map((item, index) => {
    const read = (field) => {
      const el = document.querySelector(`[data-field="${field}"][data-index="${index}"]`);
      return el ? el.value : item[field];
    };
    return { ...item, ...collectFields(key, index) };
  });
  body.education = collectList("education");
  body.skills = collectList("skills").map((s) => ({ ...s, proficiency: Number(s.proficiency || 50) }));
  body.projects = collectList("projects").map((p) => ({
    ...p,
    technologies: String(p.technologies || "").split(",").map((t) => t.trim()).filter(Boolean),
  }));
  body.experience = collectList("experience").map((x) => ({ ...x, currentlyWorking: !!x.currentlyWorking }));
  body.certifications = collectList("certifications");
  body.achievements = collectList("achievements");
  return body;
}

function collectFields(key, index) {
  const prefix = key === "education" ? ["institution", "degree", "fieldOfStudy", "startDate", "endDate", "grade", "description"]
    : key === "skills" ? ["skillName", "category", "proficiency"]
    : key === "projects" ? ["name", "description", "technologies", "githubUrl", "liveUrl", "startDate", "endDate"]
    : key === "experience" ? ["company", "role", "location", "startDate", "endDate", "currentlyWorking", "description"]
    : key === "certifications" ? ["name", "issuer", "issueDate", "credentialUrl", "description"]
    : ["title", "description", "date"];
  const result = {};
  prefix.forEach((field) => {
    const el = document.querySelector(`[data-field="${field}"][data-index="${index}"]`);
    if (el) result[field] = el.type === "checkbox" ? el.checked : el.value;
  });
  return result;
}

/* ---------- actions ---------- */

async function saveResume(analyzeAfter) {
  const body = collect();
  if (!body.title) {
    showBuilderMessage("Title is required.", true);
    return;
  }
  document.getElementById("save-btn").disabled = true;
  showBuilderMessage("Saving resume...");
  try {
    const url = resumeId ? `/api/resume/${resumeId}` : "/api/resume";
    const method = resumeId ? "PUT" : "POST";
    const result = await api.request(url, { method, body });
    resumeId = result.data.id;
    showBuilderMessage(`Resume saved (version ${result.data.versionCount}).`);
    if (analyzeAfter) {
      window.location.href = `/resume-analysis.html?id=${resumeId}`;
    }
  } catch (err) {
    showBuilderMessage(err.message, true);
  } finally {
    document.getElementById("save-btn").disabled = false;
  }
}

function buildPreviewHtml(body) {
  const section = (title, html) => (html ? `<section class="rp-sec"><h3>${title}</h3>${html}</section>` : "");
  const edu = body.education.map((e) => `
    <p class="rp-item"><strong>${escapeHtml(e.degree || "")}</strong> — ${escapeHtml(e.institution || "")}
      <span class="rp-date">${fmtDate(e.startDate)} — ${fmtDate(e.endDate)}${e.grade ? ` · ${escapeHtml(e.grade)}` : ""}</span></p>`).join("");
  const skills = body.skills.map((s) => `<span class="rp-chip">${escapeHtml(s.skillName)}</span>`).join("");
  const projects = body.projects.map((p) => `
    <p class="rp-item"><strong>${escapeHtml(p.name)}</strong>
      ${(p.technologies || []).length ? `<span class="rp-tech">${escapeHtml(p.technologies.join(", "))}</span>` : ""}
      ${p.description ? `<br>${escapeHtml(p.description)}` : ""}</p>`).join("");
  const experience = body.experience.map((x) => `
    <p class="rp-item"><strong>${escapeHtml(x.role)}</strong> — ${escapeHtml(x.company)}
      <span class="rp-date">${fmtDate(x.startDate)} — ${x.currentlyWorking ? "Present" : fmtDate(x.endDate)}</span>
      ${x.description ? `<br>${escapeHtml(x.description)}` : ""}</p>`).join("");
  const certs = body.certifications.map((c) => `<p class="rp-item"><strong>${escapeHtml(c.name)}</strong> — ${escapeHtml(c.issuer || "")} <span class="rp-date">${fmtDate(c.issueDate)}</span></p>`).join("");
  const achievements = body.achievements.map((a) => `<p class="rp-item"><strong>${escapeHtml(a.title)}</strong>${a.description ? ` — ${escapeHtml(a.description)}` : ""}</p>`).join("");
  return `
    <header class="rp-head">
      <h1>${escapeHtml(body.fullName || "Your Name")}</h1>
      <p>${escapeHtml(body.email || "")}${body.phone ? " · " + escapeHtml(body.phone) : ""}${body.location ? " · " + escapeHtml(body.location) : ""}</p>
      <p class="rp-links">${[body.githubUrl, body.linkedinUrl, body.portfolioUrl].filter(Boolean).map(escapeHtml).join(" · ")}</p>
    </header>
    ${section("Professional Summary", body.summary ? `<p>${escapeHtml(body.summary)}</p>` : "")}
    ${section("Career Objective", body.careerObjective ? `<p>${escapeHtml(body.careerObjective)}</p>` : "")}
    ${section("Education", edu)}
    ${section("Skills", skills ? `<div class="rp-chips">${skills}</div>` : "")}
    ${section("Projects", projects)}
    ${section("Experience", experience)}
    ${section("Certifications", certs)}
    ${section("Achievements", achievements)}`;
}

function openPreview() {
  const modal = document.getElementById("preview-modal");
  document.getElementById("preview-content").innerHTML = buildPreviewHtml(collect());
  modal.classList.remove("hidden");
}

function closePreview() {
  document.getElementById("preview-modal").classList.add("hidden");
}

function showBuilderMessage(message, isError) {
  const el = document.getElementById("builder-message");
  el.textContent = message;
  el.classList.remove("hidden");
  el.classList.toggle("error", !!isError);
}

/* ---------- init ---------- */

document.addEventListener("DOMContentLoaded", () => {
  document.getElementById("logout-btn").addEventListener("click", () => auth.logout());
  document.getElementById("save-btn").addEventListener("click", () => saveResume(false));
  document.getElementById("save-analyze-btn").addEventListener("click", () => saveResume(true));
  document.getElementById("save-btn-2").addEventListener("click", () => saveResume(false));
  document.getElementById("save-analyze-btn-2").addEventListener("click", () => saveResume(true));
  document.getElementById("preview-btn").addEventListener("click", openPreview);
  document.getElementById("preview-btn-2").addEventListener("click", openPreview);
  document.getElementById("close-preview-btn").addEventListener("click", closePreview);
  document.querySelector(".modal-backdrop").addEventListener("click", closePreview);
  document.getElementById("print-btn").addEventListener("click", () => window.print());
  document.getElementById("retry-btn").addEventListener("click", init);

  document.querySelectorAll("[data-add]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const key = btn.dataset.add;
      const blank = {
        education: { institution: "", degree: "", fieldOfStudy: "", startDate: "", endDate: "", grade: "", description: "" },
        skills: { skillName: "", category: "PROGRAMMING", proficiency: 70 },
        projects: { name: "", description: "", technologies: [], githubUrl: "", liveUrl: "", startDate: "", endDate: "" },
        experience: { company: "", role: "", location: "", startDate: "", endDate: "", currentlyWorking: false, description: "" },
        certifications: { name: "", issuer: "", issueDate: "", credentialUrl: "", description: "" },
        achievements: { title: "", description: "", date: "" },
      }[key];
      state[key].push(blank);
      renderAll();
    });
  });

  init();
});

async function init() {
  const loading = document.getElementById("state-loading");
  const error = document.getElementById("state-error");
  loading.classList.remove("hidden");
  error.classList.add("hidden");
  try {
    const params = new URLSearchParams(window.location.search);
    resumeId = params.get("id") ? Number(params.get("id")) : null;
    if (resumeId) {
      document.getElementById("builder-title").textContent = "Edit Your Resume";
      const result = await api.get(`/api/resume/${resumeId}`);
      fillForm(result.data);
    } else {
      const prefill = await api.get("/api/resume/prefill");
      fillForm(prefill.data);
      prefilled = true;
    }
    document.getElementById("builder").classList.remove("hidden");
  } catch (err) {
    loading.classList.add("hidden");
    error.classList.remove("hidden");
    document.getElementById("error-message").textContent = err.message;
    return;
  }
  loading.classList.add("hidden");
}

function fillForm(data) {
  document.getElementById("f-title").value = data.title || "";
  document.getElementById("f-name").value = data.fullName || "";
  document.getElementById("f-email").value = data.email || "";
  document.getElementById("f-phone").value = data.phone || "";
  document.getElementById("f-location").value = data.location || "";
  document.getElementById("f-summary").value = data.summary || "";
  document.getElementById("f-objective").value = data.careerObjective || "";
  document.getElementById("f-github").value = data.githubUrl || "";
  document.getElementById("f-linkedin").value = data.linkedinUrl || "";
  document.getElementById("f-portfolio").value = data.portfolioUrl || "";
  state.education = data.education || [];
  state.skills = data.skills || [];
  state.projects = data.projects || [];
  state.experience = data.experience || [];
  state.certifications = data.certifications || [];
  state.achievements = data.achievements || [];
  renderAll();
}
