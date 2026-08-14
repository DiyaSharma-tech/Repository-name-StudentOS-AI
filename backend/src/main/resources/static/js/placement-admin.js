init();

let editingDriveId = null;
let drivesCache = [];

async function init() {
  if (!auth.requireAuthentication()) return;
  document.getElementById("logout-btn").addEventListener("click", () => auth.logout());

  try {
    const user = await auth.getCurrentUser();
    if (user.role !== "ADMIN") {
      showToast("Access denied", "The placement office requires an ADMIN account.");
      setTimeout(() => (window.location.href = "/placement.html"), 1500);
      return;
    }
  } catch {
    return;
  }

  document.getElementById("tab-overview").addEventListener("click", () => switchTab("overview"));
  document.getElementById("tab-drives").addEventListener("click", () => switchTab("drives"));
  document.getElementById("tab-pipeline").addEventListener("click", () => switchTab("pipeline"));
  document.getElementById("new-drive-btn").addEventListener("click", () => openDriveModal());
  document.getElementById("drive-modal-cancel").addEventListener("click", () => closeDriveModal());
  document.getElementById("drive-modal-save").addEventListener("click", saveDrive);
  document.getElementById("app-modal-close").addEventListener("click", () =>
    document.getElementById("app-modal").classList.add("hidden"));
  document.getElementById("pipeline-filter-btn").addEventListener("click", () => loadPipeline());

  loadOverview();
  loadDrives();
  loadPipeline();
}

function switchTab(tab) {
  const tabs = { overview: "tab-overview", drives: "tab-drives", pipeline: "tab-pipeline" };
  const views = { overview: "view-overview", drives: "view-drives", pipeline: "view-pipeline" };
  for (const [key, btnId] of Object.entries(tabs)) {
    document.getElementById(btnId).classList.toggle("active", key === tab);
    document.getElementById(views[key]).classList.toggle("hidden", key !== tab);
  }
}

// ------------------------------------------------------------------
// Overview
// ------------------------------------------------------------------

async function loadOverview() {
  const el = document.getElementById("dashboard-stats");
  el.innerHTML = '<div class="state-box"><div class="spinner"></div></div>';
  try {
    const res = await api.get("/api/admin/placement/dashboard");
    const d = res.data;
    const a = d.analytics;
    const cards = [
      ["Applications", a.applications], ["Shortlisted", a.shortlisted],
      ["Interviews", a.interviews], ["Offers", a.offers], ["Rejected", a.rejected],
      ["Shortlist rate", a.shortlistRate + "%"], ["Interview rate", a.interviewRate + "%"],
      ["Offer rate", a.offerRate + "%"],
      ["Open drives", d.openDrives], ["Total drives", d.totalDrives],
      ["Companies", d.totalCompanies],
    ];
    el.innerHTML = `<div class="stats-grid">${cards.map(([l, v]) =>
      `<div class="stat-card"><div class="stat-value">${v}</div><div class="stat-label">${escapeHtml(l)}</div></div>`).join("")}
    </div>`;
  } catch (err) {
    el.innerHTML = `<div class="state-box"><p>${escapeHtml(err.message)}</p></div>`;
  }
}

// ------------------------------------------------------------------
// Drives
// ------------------------------------------------------------------

async function loadDrives() {
  const list = document.getElementById("drives-list");
  list.innerHTML = '<div class="state-box"><div class="spinner"></div><p>Loading drives...</p></div>';
  try {
    const res = await api.get("/api/admin/placement/drives");
    const data = res.data;
    drivesCache = data || [];
    list.innerHTML = "";
    if (drivesCache.length === 0) {
      list.innerHTML = '<div class="state-box"><p>No drives yet - create one.</p></div>';
      return;
    }
    drivesCache.forEach((d) => {
      const row = document.createElement("div");
      row.className = "drive-row";
      row.innerHTML = `
        <div>
          <div class="d-title">#${d.id} ${escapeHtml(d.title)}</div>
          <div class="d-meta">${escapeHtml(d.companyName)} &middot; ${escapeHtml(d.role)} &middot; Deadline: ${d.applicationDeadline || "not set"}</div>
        </div>
        <div class="d-right">
          <span class="badge ${d.status}">${d.status}</span>
          <button class="nav-btn" data-edit="${d.id}">Edit</button>
          <button class="nav-btn" data-status="${d.id}">Advance status</button>
          <button class="nav-btn" data-delete="${d.id}">Delete</button>
        </div>`;
      row.querySelector("[data-edit]").addEventListener("click", () => openDriveModal(d));
      row.querySelector("[data-status]").addEventListener("click", () => advanceDrive(d));
      row.querySelector("[data-delete]").addEventListener("click", () => deleteDrive(d.id));
      list.appendChild(row);
    });
  } catch (err) {
    list.innerHTML = `<div class="state-box"><p>${escapeHtml(err.message)}</p></div>`;
  }
}

const NEXT_STATUS = {
  UPCOMING: ["OPEN", "CANCELLED"],
  OPEN: ["CLOSED", "CANCELLED"],
  CLOSED: ["COMPLETED", "CANCELLED"],
};

async function advanceDrive(d) {
  const options = NEXT_STATUS[d.status] || [];
  if (options.length === 0) {
    showToast("No transition", `${d.status} drives cannot change status.`);
    return;
  }
  const target = prompt(`Advance drive #${d.id} to: ${options.join(" / ")}`);
  if (!target) return;
  const normalized = target.trim().toUpperCase();
  if (!options.includes(normalized)) {
    showToast("Invalid", `Allowed transitions: ${options.join(", ")}`);
    return;
  }
  try {
    await api.put(`/api/admin/placement/drives/${d.id}/status`, { status: normalized });
    showToast("Updated", `Drive #${d.id} is now ${normalized}.`);
    loadDrives();
    loadOverview();
  } catch (err) {
    showToast("Failed", err.message);
  }
}

async function deleteDrive(driveId) {
  if (!confirm(`Delete drive #${driveId}? Only drives without applications can be deleted.`)) return;
  try {
    await api.delete(`/api/admin/placement/drives/${driveId}`);
    showToast("Deleted", `Drive #${driveId} deleted.`);
    loadDrives();
    loadOverview();
  } catch (err) {
    showToast("Failed", err.message);
  }
}

function openDriveModal(drive) {
  editingDriveId = drive ? drive.id : null;
  document.getElementById("drive-modal-title").textContent = drive ? `Edit drive #${drive.id}` : "New placement drive";
  const f = (id) => document.getElementById(id);
  f("f-company-id").value = drive ? drive.companyId : "";
  f("f-title").value = drive ? drive.title : "";
  f("f-role").value = drive ? drive.role : "";
  f("f-location").value = drive ? (drive.location || "") : "";
  f("f-drive-type").value = drive ? (drive.driveType || "ON_CAMPUS") : "ON_CAMPUS";
  f("f-start-date").value = drive ? (drive.startDate || "") : "";
  f("f-end-date").value = drive ? (drive.endDate || "") : "";
  f("f-deadline").value = drive ? (drive.applicationDeadline || "") : "";
  f("f-cgpa").value = drive ? (drive.minimumCgpa ?? "") : "";
  f("f-backlogs").value = drive ? (drive.maximumBacklogs ?? "") : "";
  f("f-degree").value = drive ? (drive.requiredDegree || "") : "";
  f("f-branch").value = drive ? (drive.requiredBranch || "") : "";
  f("f-salary-min").value = drive ? (drive.salaryMin ?? "") : "";
  f("f-salary-max").value = drive ? (drive.salaryMax ?? "") : "";
  f("f-skills").value = drive ? (drive.requiredSkills || []).join(", ") : "";
  f("f-description").value = drive ? (drive.description || "") : "";
  document.getElementById("drive-modal").classList.remove("hidden");
}

function closeDriveModal() {
  document.getElementById("drive-modal").classList.add("hidden");
  editingDriveId = null;
}

async function saveDrive() {
  const f = (id) => document.getElementById(id).value.trim();
  const body = {
    companyId: Number(f("f-company-id")),
    title: f("f-title"),
    role: f("f-role"),
    description: document.getElementById("f-description").value.trim() || null,
    location: f("f-location") || null,
    driveType: f("f-drive-type") || "ON_CAMPUS",
    startDate: f("f-start-date") || null,
    endDate: f("f-end-date") || null,
    applicationDeadline: f("f-deadline") || null,
    minimumCgpa: f("f-cgpa") ? Number(f("f-cgpa")) : null,
    maximumBacklogs: f("f-backlogs") ? Number(f("f-backlogs")) : null,
    requiredDegree: f("f-degree") || null,
    requiredBranch: f("f-branch") || null,
    requiredSkills: document.getElementById("f-skills").value.split(",").map((s) => s.trim()).filter(Boolean),
    salaryMin: f("f-salary-min") ? Number(f("f-salary-min")) : null,
    salaryMax: f("f-salary-max") ? Number(f("f-salary-max")) : null,
  };
  try {
    if (editingDriveId) {
      await api.put(`/api/admin/placement/drives/${editingDriveId}`, body);
      showToast("Saved", `Drive #${editingDriveId} updated.`);
    } else {
      await api.post("/api/admin/placement/drives", body);
      showToast("Created", "New drive created.");
    }
    closeDriveModal();
    loadDrives();
    loadOverview();
  } catch (err) {
    showToast("Failed", err.message);
  }
}

// ------------------------------------------------------------------
// Pipeline
// ------------------------------------------------------------------

const STATUS_STEPS = {
  APPLIED: ["SHORTLISTED", "REJECTED"],
  SHORTLISTED: ["ASSESSMENT", "REJECTED"],
  ASSESSMENT: ["INTERVIEW", "REJECTED"],
  INTERVIEW: ["SELECTED", "REJECTED"],
  SELECTED: ["OFFERED", "REJECTED"],
};

async function loadPipeline() {
  const list = document.getElementById("pipeline-list");
  list.innerHTML = '<div class="state-box"><div class="spinner"></div><p>Loading candidates...</p></div>';
  const driveId = document.getElementById("pipeline-drive-id").value.trim();
  const status = document.getElementById("pipeline-status").value;
  const params = new URLSearchParams();
  if (driveId) params.set("driveId", driveId);
  if (status) params.set("status", status);
  try {
    const res = await api.get("/api/admin/placement/applications?" + params.toString());
    const apps = res.data || [];
    list.innerHTML = "";
    if (apps.length === 0) {
      list.innerHTML = '<div class="state-box"><p>No candidates match the filter.</p></div>';
      return;
    }
    apps.forEach((a) => {
      const row = document.createElement("div");
      row.className = "app-row";
      row.style.cursor = "pointer";
      row.innerHTML = `
        <div>
          <div class="d-title">${escapeHtml(a.studentName)}</div>
          <div class="d-meta">${escapeHtml(a.studentEmail)} &middot; #${a.id} &middot; ${escapeHtml(a.driveTitle || "Drive " + a.driveId)} &middot; ${escapeHtml(a.role)}</div>
        </div>
        <div class="d-right">
          <span class="a-status">${escapeHtml(a.status)}</span>
          <button class="nav-btn" data-open="${a.id}">Manage</button>
        </div>`;
      row.querySelector("[data-open]").addEventListener("click", () => openApplication(a));
      list.appendChild(row);
    });
  } catch (err) {
    list.innerHTML = `<div class="state-box"><p>${escapeHtml(err.message)}</p></div>`;
  }
}

async function openApplication(a) {
  const modal = document.getElementById("app-modal");
  const body = document.getElementById("app-modal-body");
  document.getElementById("app-modal-title").textContent = `${a.studentName} - ${a.driveTitle || "Drive " + a.driveId}`;
  const options = STATUS_STEPS[a.status] || [];
  const statusButtons = options.length > 0
    ? `<div class="status-options">${options.map((s) =>
        `<button class="nav-btn" data-next-status="${s}">${s}</button>`).join("")}
        <button class="nav-btn" data-next-status="REJECTED">REJECTED</button></div>`
    : `<p class="muted">No further workflow transitions for ${escapeHtml(a.status)}.</p>`;
  body.innerHTML = `
    <p class="muted">Applied: ${formatDate(a.appliedAt)} &middot; Last updated: ${formatDate(a.lastUpdatedAt)}</p>
    <div class="action-bar">
      ${a.status === "SHORTLISTED" || a.status === "ASSESSMENT" || a.status === "INTERVIEW"
        ? `<button class="nav-btn" data-schedule-round>+ Schedule round</button>` : ""}
      ${a.status === "SELECTED" ? `<button class="nav-btn" data-make-offer>+ Create offer</button>` : ""}
    </div>
    <h4 style="margin-top:14px;">Workflow status</h4>
    ${statusButtons}
    <div id="app-modal-notes" style="margin-top:10px;"></div>
    <div id="app-modal-rounds" style="margin-top:14px;"></div>
    <div id="app-modal-offer" style="margin-top:14px;"></div>`;
  modal.classList.remove("hidden");

  body.querySelectorAll("[data-next-status]").forEach((btn) =>
    btn.addEventListener("click", () => changeStatus(a.id, btn.dataset.nextStatus)));
  const scheduleBtn = body.querySelector("[data-schedule-round]");
  if (scheduleBtn) scheduleBtn.addEventListener("click", () => scheduleRound(a));
  const offerBtn = body.querySelector("[data-make-offer]");
  if (offerBtn) offerBtn.addEventListener("click", () => createOffer(a));

  loadAdminDetail(a.id);
}

async function loadAdminDetail(applicationId) {
  const body = document.getElementById("app-modal-body");
  try {
    const res = await api.get(`/api/admin/placement/applications/${applicationId}`);
    const d = res.data;
    const rounds = (d.interviewRounds || []).map((r) => `
      <div class="round-card">
        <strong>Round ${r.roundNumber}: ${escapeHtml(r.roundType)}</strong> &middot; ${escapeHtml(r.status)}
        ${r.scheduledAt ? "<br />Scheduled: " + formatDate(r.scheduledAt) : ""}
        ${r.result ? "<br />Result: " + escapeHtml(r.result) : ""}
        ${r.feedback ? "<br />Feedback: " + escapeHtml(r.feedback) : ""}
      </div>`).join("");
    const offer = d.offer ? `
      <div class="offer-box">
        <strong>Offer: ${escapeHtml(d.offer.role)}</strong> &middot; ${escapeHtml(d.offer.status)}
        ${d.offer.salary ? "<br />CTC: " + escapeHtml(d.offer.salary) : ""}
        ${d.offer.joiningDate ? "<br />Joining: " + escapeHtml(d.offer.joiningDate) : ""}
      </div>` : "";
    document.getElementById("app-modal-rounds").innerHTML = rounds
      ? `<h4>Interview rounds</h4><div class="rounds-grid">${rounds}</div>` : "";
    document.getElementById("app-modal-offer").innerHTML = offer ? `<h4>Offer</h4>${offer}` : "";
  } catch {
    /* detail is supplemental; core modal still works */
  }
}

async function changeStatus(applicationId, status) {
  const notes = prompt(`Notes for ${status} (optional):`) || null;
  try {
    await api.put(`/api/admin/placement/applications/${applicationId}/status`, { status, notes });
    showToast("Updated", `Application #${applicationId} -> ${status}.`);
    loadPipeline();
  } catch (err) {
    showToast("Failed", err.message);
  }
}

async function scheduleRound(a) {
  const type = prompt("Round type (ONLINE_ASSESSMENT, CODING, TECHNICAL, SYSTEM_DESIGN, HR, MANAGERIAL, FINAL):");
  if (!type) return;
  const when = prompt("Scheduled time (YYYY-MM-DDTHH:MM, blank = TBD):") || null;
  try {
    await api.post(`/api/admin/placement/applications/${a.id}/rounds`, { type: type.trim().toUpperCase(), scheduledAt: when });
    showToast("Scheduled", "Interview round scheduled.");
    openApplication(a);
  } catch (err) {
    showToast("Failed", err.message);
  }
}

async function createOffer(a) {
  const role = prompt("Offer role:") || a.role;
  const salary = prompt("Salary (optional):") || null;
  const location = prompt("Location (optional):") || null;
  const joining = prompt("Joining date (YYYY-MM-DD, optional):") || null;
  try {
    await api.post(`/api/admin/placement/applications/${a.id}/offer`, {
      role, salary: salary ? Number(salary) : null, location, offerDate: null, joiningDate: joining,
    });
    showToast("Offer created", `Offer for ${a.studentName} recorded.`);
    loadPipeline();
  } catch (err) {
    showToast("Failed", err.message);
  }
}

// ------------------------------------------------------------------
// Helpers
// ------------------------------------------------------------------

function showToast(title, message) {
  const toast = document.getElementById("toast");
  document.getElementById("toast-title").textContent = title;
  document.getElementById("toast-message").textContent = message;
  toast.classList.remove("hidden");
  setTimeout(() => toast.classList.add("hidden"), 6000);
}

function formatDate(value) {
  if (!value) return "";
  const d = new Date(value);
  return isNaN(d.getTime()) ? value : d.toLocaleString();
}

function escapeHtml(s) {
  return String(s ?? "").replace(/[&<>"']/g, (c) => ({
    "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;",
  }[c]));
}
