if (!auth.requireAuthentication()) {
  // redirected to login
} else {
  loadProfile();
}

function showLoading() {
  document.getElementById("state-loading").classList.remove("hidden");
  document.getElementById("state-error").classList.add("hidden");
  document.getElementById("state-empty").classList.add("hidden");
  document.getElementById("state-success").classList.add("hidden");
}

function showError(message) {
  document.getElementById("state-loading").classList.add("hidden");
  document.getElementById("state-error").classList.remove("hidden");
  document.getElementById("state-empty").classList.add("hidden");
  document.getElementById("state-success").classList.add("hidden");
  document.getElementById("error-message").textContent = message;
}

function showEmpty() {
  document.getElementById("state-loading").classList.add("hidden");
  document.getElementById("state-error").classList.add("hidden");
  document.getElementById("state-empty").classList.remove("hidden");
  document.getElementById("state-success").classList.add("hidden");
  document.getElementById("edit-btn").disabled = true;
}

function showSuccess() {
  document.getElementById("state-loading").classList.add("hidden");
  document.getElementById("state-error").classList.add("hidden");
  document.getElementById("state-empty").classList.add("hidden");
  document.getElementById("state-success").classList.remove("hidden");
  document.getElementById("edit-btn").disabled = false;
}

async function loadProfile() {
  showLoading();
  try {
    const data = await api.get("/api/profile");
    renderProfile(data.data);
    showSuccess();
  } catch (err) {
    if (err.message === "Student profile not found") {
      showEmpty();
    } else {
      showError(err.message);
    }
  }
}

function infoItem(label, value) {
  const hasValue = value !== null && value !== undefined && String(value).trim() !== "";
  return `
    <div class="info-item">
      <label>${label}</label>
      <div class="value">${hasValue ? escapeHtml(String(value)) : "—"}</div>
    </div>`;
}

function chipList(items, weak) {
  const list = Array.isArray(items) ? items.filter((i) => i) : [];
  if (list.length === 0) return '<div class="value">—</div>';
  return `<div class="chip-list">${list
    .map((item) => `<span class="chip${weak ? " weak" : ""}">${escapeHtml(item)}</span>`)
    .join("")}</div>`;
}

function escapeHtml(text) {
  return text
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}

function linkItem(label, url) {
  const hasValue = url && /^https?:\/\//.test(url);
  if (!hasValue) return `<span class="value">—</span>`;
  return `<a href="${escapeHtml(url)}" target="_blank" rel="noopener noreferrer">${escapeHtml(label)}</a>`;
}

function renderProfile(p) {
  document.getElementById("personal-info").innerHTML =
    infoItem("Full Name", p.name) +
    infoItem("Email", p.email) +
    infoItem("Phone Number", p.phone);

  document.getElementById("academic-info").innerHTML =
    infoItem("College", p.college) +
    infoItem("Department", p.department) +
    infoItem("Branch", p.branch) +
    infoItem("Semester", p.semester) +
    infoItem("Section", p.section);

  document.getElementById("skills-info").innerHTML =
    `<div class="info-item"><label>Skills</label>${chipList(p.skills)}</div>` +
    `<div class="info-item"><label>Interests</label>${chipList(p.interests)}</div>` +
    `<div class="info-item"><label>Favorite Subjects</label>${chipList(p.favoriteSubjects)}</div>` +
    `<div class="info-item"><label>Weak Subjects</label>${chipList(p.weakSubjects, true)}</div>`;

  document.getElementById("career-info").innerHTML =
    infoItem("Career Goal", p.careerGoal) + infoItem("Dream Company", p.dreamCompany);

  document.getElementById("links-info").innerHTML =
    linkItem("GitHub", p.githubUrl) + linkItem("LinkedIn", p.linkedinUrl);
}

document.getElementById("retry-btn").addEventListener("click", loadProfile);

document.getElementById("logout-btn").addEventListener("click", () => {
  auth.logout();
});

document.getElementById("complete-btn").addEventListener("click", () => {
  alert("Profile completion will be available in the next update (Profile Update story).");
});

document.getElementById("edit-btn").addEventListener("click", () => {
  alert("Profile editing will be available in the next update (Profile Update story).");
});