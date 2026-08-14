if (!auth.requireAuthentication()) {
  // redirected
} else {
  initApplications();
}

let allApplications = [];
let activeFilter = "";

function initApplications() {
  document.getElementById("logout-btn").addEventListener("click", () => auth.logout());

  document.querySelectorAll(".filter-chip").forEach((btn) => {
    btn.addEventListener("click", () => {
      document.querySelectorAll(".filter-chip").forEach((b) => b.classList.remove("active"));
      btn.classList.add("active");
      activeFilter = btn.dataset.status;
      renderApplications();
    });
  });

  const historyDialog = document.getElementById("history-dialog");
  document.getElementById("close-history-btn").addEventListener("click", () => historyDialog.close());

  loadApplications();
}

async function loadApplications() {
  const container = document.getElementById("applications-list");
  container.innerHTML = '<div class="state-box"><div class="spinner"></div><p>Loading your applications...</p></div>';

  try {
    const res = await api.get("/api/applications/my");
    allApplications = res.data || [];
    updateSummary();
    renderApplications();
  } catch (err) {
    container.innerHTML = `<div class="state-box"><p>${escapeHtml(err.message)}</p></div>`;
  }
}

function updateSummary() {
  const total = allApplications.length;
  const review = allApplications.filter((a) => a.status === "APPLIED" || a.status === "UNDER_REVIEW").length;
  const interview = allApplications.filter((a) => a.status === "SHORTLISTED" || a.status === "INTERVIEW").length;
  const offered = allApplications.filter((a) => a.status === "OFFERED" || a.status === "SELECTED").length;

  document.getElementById("count-total").textContent = total;
  document.getElementById("count-review").textContent = review;
  document.getElementById("count-interview").textContent = interview;
  document.getElementById("count-offered").textContent = offered;
}

function renderApplications() {
  const container = document.getElementById("applications-list");
  const filtered = activeFilter
    ? allApplications.filter((a) => a.status === activeFilter)
    : allApplications;

  if (!filtered.length) {
    container.innerHTML = `<div class="state-box"><p>${activeFilter ? `No applications with status "${activeFilter}".` : "You haven't applied to any opportunities yet."}</p><a class="nav-btn primary-btn" href="/opportunities.html" style="margin-top: 12px; display: inline-block;">Browse Opportunities</a></div>`;
    return;
  }

  container.innerHTML = filtered.map((a) => {
    const statusClass = `status-${(a.status || "applied").toLowerCase()}`;
    const canWithdraw = a.status === "INTERESTED" || a.status === "APPLIED";
    const deadlineText = a.deadline ? `Deadline ${formatDate(a.deadline)}${a.daysRemaining !== null ? ` (${a.daysRemaining} days left)` : ""}` : "";

    return `
      <div class="app-card">
        <div class="app-main">
          <div class="app-title-row">
            <a class="app-title" href="/opportunity-details.html?id=${a.opportunityId}">${escapeHtml(a.opportunityTitle)}</a>
            <span class="status-badge ${statusClass}">${escapeHtml((a.status || "").replace("_", " "))}</span>
            ${a.matchScore != null ? `<span class="score-pill">Match ${a.matchScore}%</span>` : ""}
          </div>
          <div class="app-company">${escapeHtml(a.companyName || "Organization")}</div>
          <div class="app-meta">
            <span>📅 Applied: ${formatDate(a.appliedAt)}</span>
            ${a.lastUpdatedAt ? `<span>🔄 Updated: ${formatDate(a.lastUpdatedAt)}</span>` : ""}
            ${deadlineText ? `<span>⏳ ${deadlineText}</span>` : ""}
            ${a.resumeId ? `<span>📄 Resume #${a.resumeId}</span>` : ""}
          </div>
          ${a.nextStep ? `<div class="app-next-step">💡 <strong>Next Step:</strong> ${escapeHtml(a.nextStep)}</div>` : ""}
            ${a.coverLetter ? `<div class="timeline-notes" style="margin-top: 6px;"><strong>Cover Note:</strong> ${escapeHtml(a.coverLetter)}</div>` : ""}
          ${a.notes ? `<div class="timeline-notes" style="margin-top: 6px;"><strong>Notes:</strong> ${escapeHtml(a.notes)}</div>` : ""}
        </div>
        <div class="app-side">
          <div class="app-actions">
            <a class="nav-btn" href="/opportunity-details.html?id=${a.opportunityId}">View Details</a>
            <button class="nav-btn" onclick="prepareApp(${a.id})">Prepare</button>
            <button class="nav-btn" onclick="addNote(${a.id})">Add Note</button>
            <button class="nav-btn" onclick="recordEvent(${a.id})">Record Event</button>
            <button class="nav-btn" onclick="viewHistory(${a.id})">Timeline</button>
            ${canWithdraw ? `<button class="nav-btn danger-btn" onclick="withdrawApp(${a.id})">Withdraw</button>` : ""}
          </div>
        </div>
      </div>
    `;
  }).join("");
}

window.viewHistory = function(applicationId) {
  const app = allApplications.find((a) => a.id === applicationId);
  if (!app) return;

  document.getElementById("history-dialog-title").textContent = `Timeline: ${app.opportunityTitle}`;
  const historyList = app.history || [];

  const content = document.getElementById("history-dialog-content");
  if (!historyList.length) {
    content.innerHTML = `<p class="muted">No history entries recorded yet.</p>`;
  } else {
    content.innerHTML = `
      <div class="timeline-list">
        ${historyList.map((h) => `
          <div class="timeline-item">
            <div class="timeline-head">
              <span class="status-badge status-${(h.toStatus || "").toLowerCase()}">${escapeHtml(h.toStatus || "")}</span>
              <span class="timeline-time">${formatDate(h.changedAt)}</span>
            </div>
            ${h.notes ? `<div class="timeline-notes">${escapeHtml(h.notes)}</div>` : ""}
          </div>
        `).join("")}
      </div>
    `;
  }

  document.getElementById("history-dialog").showModal();
};

window.prepareApp = async function(applicationId) {
  try {
    const res = await api.post(`/api/applications/${applicationId}/prepare`, {});
    const prep = res.data;
    document.getElementById("history-dialog-title").textContent = `Preparation: ${prep.opportunityTitle}`;
    const items = (prep.checklist || []).map((item) => `
      <div class="timeline-item">
        <div class="timeline-head">
          <span class="status-badge status-${escapeHtml((item.status || "").toLowerCase())}">${escapeHtml(item.status || "")}</span>
          <strong>${escapeHtml(item.label || item.key)}</strong>
        </div>
        <div class="timeline-notes">${escapeHtml(item.detail || "")}</div>
      </div>`).join("");
    const actions = (prep.actions || []).map((a) =>
      `<a class="nav-btn" href="${escapeHtml(a.href)}">${escapeHtml(a.label)}</a>`).join("");
    document.getElementById("history-dialog-content").innerHTML = `
      <div class="app-next-step"><strong>${escapeHtml(prep.advisorDecision)}:</strong> ${escapeHtml(prep.advisorExplanation)}</div>
      <div class="app-meta" style="margin: 10px 0;">
        <span>Match ${prep.matchScore}%</span>
        <span>${escapeHtml(prep.matchLevel)}</span>
        <span>${escapeHtml(prep.eligibilityStatus)}</span>
      </div>
      <div class="timeline-list">${items}</div>
      <div class="app-actions" style="margin-top: 14px;">${actions}</div>`;
    document.getElementById("history-dialog").showModal();
  } catch (err) {
    showToast(err.message || "Preparation is unavailable.");
  }
};

window.addNote = async function(applicationId) {
  const app = allApplications.find((a) => a.id === applicationId);
  const note = prompt("Add or update your private application note:", app?.notes || "");
  if (note === null) return;
  try {
    await api.patch(`/api/applications/${applicationId}`, { notes: note });
    showToast("Application note saved.");
    await loadApplications();
  } catch (err) {
    showToast(err.message || "Failed to save note.");
  }
};

window.recordEvent = async function(applicationId) {
  const status = prompt("Record status: APPLIED, ASSESSMENT, SHORTLISTED, INTERVIEW, OFFER, SELECTED, REJECTED, WITHDRAWN");
  if (!status) return;
  const notes = prompt("Optional event note:", "") || "";
  try {
    await api.post(`/api/applications/${applicationId}/event`, { status, notes });
    showToast("Application event recorded.");
    await loadApplications();
  } catch (err) {
    showToast(err.message || "Failed to record event.");
  }
};

window.withdrawApp = async function(applicationId) {
  if (!confirm("Are you sure you want to withdraw this application? This action cannot be undone.")) {
    return;
  }

  try {
    await api.post(`/api/applications/${applicationId}/withdraw`, {});
    showToast("Application withdrawn successfully.");
    await loadApplications();
  } catch (err) {
    showToast(err.message || "Failed to withdraw application.");
  }
};

function formatDate(iso) {
  if (!iso) return "—";
  try {
    return new Date(iso).toLocaleDateString(undefined, {
      year: "numeric", month: "short", day: "numeric", hour: "2-digit", minute: "2-digit"
    });
  } catch {
    return String(iso);
  }
}

function showToast(message) {
  const toast = document.getElementById("toast");
  toast.textContent = message;
  toast.classList.remove("hidden");
  clearTimeout(showToast._t);
  showToast._t = setTimeout(() => toast.classList.add("hidden"), 4000);
}

function escapeHtml(s) {
  return String(s ?? "").replace(/[&<>"']/g, (c) => ({
    "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;",
  }[c]));
}
