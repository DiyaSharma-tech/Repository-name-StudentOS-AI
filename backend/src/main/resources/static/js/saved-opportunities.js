if (!auth.requireAuthentication()) {
  // redirected to login
} else {
  initSaved();
}

const TYPE_LABELS = {
  JOB: "Job", INTERNSHIP: "Internship", APPRENTICESHIP: "Apprenticeship",
  FREELANCE: "Freelance", HACKATHON: "Hackathon", COMPETITION: "Competition",
  SCHOLARSHIP: "Scholarship", CERTIFICATION: "Certification", OTHER: "Opportunity",
};

function initSaved() {
  document.getElementById("logout-btn").addEventListener("click", () => auth.logout());
  loadSaved();
}

async function loadSaved() {
  const list = document.getElementById("saved-list");
  try {
    const res = await api.get("/api/opportunities/saved");
    const items = res.data;
    if (!items || items.length === 0) {
      list.innerHTML = `<div class="card state-box">
          <p>Nothing saved yet.</p>
          <a class="nav-btn" href="/opportunities.html">Browse opportunities</a>
        </div>`;
      return;
    }
    list.innerHTML = items.map(cardHtml).join("");
    list.querySelectorAll(".save-btn").forEach((btn) => {
      btn.addEventListener("click", async () => {
        try {
          await api.delete(`/api/opportunities/${btn.dataset.id}/save`);
          showToast("Removed from saved");
          loadSaved();
        } catch (err) {
          showToast(err.message);
        }
      });
    });
  } catch (err) {
    list.innerHTML = `<div class="card state-box"><p>${escapeHtml(err.message)}</p></div>`;
  }
}

function cardHtml(o) {
  const deadline = o.applicationDeadline
    ? `<div class="opp-deadline ${o.deadlinePassed ? "deadline-passed" : o.daysRemaining !== null && o.daysRemaining <= 3 ? "deadline-soon" : ""}">
         Deadline ${formatDate(o.applicationDeadline)}${o.deadlinePassed ? " · passed" : o.daysRemaining !== null ? ` · ${o.daysRemaining}d left` : ""}
       </div>`
    : "";
  const badges = [
    o.applied ? `<span class="elig-pill elig-applied">Applied · ${escapeHtml(o.applicationStatus || "")}</span>` : "",
    o.eligibilityStatus ? `<span class="elig-pill elig-${o.eligibilityStatus.toLowerCase()}">${escapeHtml(o.eligibilityStatus)}</span>` : "",
  ].filter(Boolean).join(" ");
  return `
    <article class="opp-card" data-id="${o.id}">
      <div class="opp-head">
        <a class="opp-title" href="/opportunity-details.html?id=${o.id}">${escapeHtml(o.title)}</a>
        <span class="match-pill match-${pillClass(o.matchScore)}">${o.matchScore ?? "—"}% match</span>
      </div>
      <div class="opp-meta">${TYPE_LABELS[o.type] ?? o.type} · ${escapeHtml(o.companyName || "Open opportunity")} · ${escapeHtml(o.location || (o.remote ? "Remote" : "Location TBD"))}</div>
      ${badges ? `<div class="opp-badges">${badges}</div>` : ""}
      ${deadline}
      <div class="opp-actions">
        <a class="nav-btn" href="/opportunity-details.html?id=${o.id}">View</a>
        <button class="nav-btn save-btn saved" data-id="${o.id}">Remove</button>
      </div>
    </article>`;
}

function formatDate(iso) {
  try {
    return new Date(iso).toLocaleDateString();
  } catch {
    return escapeHtml(iso);
  }
}

function pillClass(score) {
  if (score === null || score === undefined) return "none";
  if (score >= 80) return "high";
  if (score >= 60) return "mid";
  return "low";
}

function showToast(message) {
  const toast = document.getElementById("toast");
  toast.textContent = message;
  toast.classList.remove("hidden");
  clearTimeout(showToast._t);
  showToast._t = setTimeout(() => toast.classList.add("hidden"), 3500);
}

function escapeHtml(s) {
  return String(s ?? "").replace(/[&<>"']/g, (c) => ({
    "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;",
  }[c]));
}
