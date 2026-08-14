if (!auth.requireAuthentication()) {
  // redirected to login
} else {
  initOpportunities();
}

let currentPage = 1;
let totalPages = 1;

const TYPE_LABELS = {
  JOB: "Job", FULL_TIME: "Full-time", PART_TIME: "Part-time", CONTRACT: "Contract",
  INTERNSHIP: "Internship", APPRENTICESHIP: "Apprenticeship",
  FREELANCE: "Freelance", HACKATHON: "Hackathon", COMPETITION: "Competition",
  SCHOLARSHIP: "Scholarship", CERTIFICATION: "Certification", OTHER: "Opportunity",
};

const STATUS_LABELS = {
  ACTIVE: "Open", CLOSED: "Closed", EXPIRED: "Expired", DRAFT: "Draft",
  PENDING: "Pending", SCHEDULED: "Scheduled",
};

const ACTION_LINKS = {
  IMPROVE_RESUME: "/resume.html",
  PRACTICE_CODING: "/coding.html",
  START_INTERVIEW: "/interview.html",
  OPEN_ROADMAP: "/roadmap.html",
};

function initOpportunities() {
  document.getElementById("logout-btn").addEventListener("click", () => auth.logout());
  document.getElementById("apply-filter-btn").addEventListener("click", () => {
    currentPage = 1;
    loadOpportunities();
  });
  document.getElementById("clear-filter-btn").addEventListener("click", () => {
    document.getElementById("search-input").value = "";
    document.getElementById("type-select").value = "";
    document.getElementById("experience-select").value = "";
    document.getElementById("remote-only").checked = false;
    document.getElementById("eligible-only").checked = false;
    document.getElementById("saved-only").checked = false;
    currentPage = 1;
    loadOpportunities();
  });
  document.getElementById("sort-select").addEventListener("change", () => {
    currentPage = 1;
    loadOpportunities();
  });
  document.getElementById("prev-page").addEventListener("click", () => {
    if (currentPage > 1) { currentPage--; loadOpportunities(); }
  });
  document.getElementById("next-page").addEventListener("click", () => {
    if (currentPage < totalPages) { currentPage++; loadOpportunities(); }
  });
  document.getElementById("search-input").addEventListener("keydown", (e) => {
    if (e.key === "Enter") {
      currentPage = 1;
      loadOpportunities();
    }
  });

  loadRecommendations();
  loadOpportunities();
}

// ------------------------------------------------------------------
// Recommendations
// ------------------------------------------------------------------

async function loadRecommendations() {
  const card = document.getElementById("recommended-card");
  try {
    const res = await api.get("/api/opportunities/recommended?limit=4");
    const recs = res.data;
    if (!recs || recs.length === 0) {
      card.classList.add("hidden");
      return;
    }
    card.innerHTML = recs.map((r) => `
      <article class="opp-card">
        <div class="opp-head">
          <a class="opp-title" href="/opportunity-details.html?id=${r.opportunity.id}">${escapeHtml(r.opportunity.title)}</a>
          <span class="match-pill match-${pillClass(r.opportunity.matchScore)}">${r.opportunity.matchScore ?? "—"}% match</span>
        </div>
        <div class="opp-meta">${TYPE_LABELS[r.opportunity.type] ?? r.opportunity.type} · ${escapeHtml(r.opportunity.companyName || "Open opportunity")} · ${escapeHtml(r.opportunity.location || (r.opportunity.remote ? "Remote" : "Location TBD"))}</div>
        <div class="opp-reasons">${r.reasons.map((x) => `<span>${escapeHtml(x)}</span>`).join("")}</div>
        <div class="opp-actions">
          <a class="nav-btn" href="/opportunity-details.html?id=${r.opportunity.id}">View details</a>
          <a class="nav-btn" href="/opportunity-match.html?id=${r.opportunity.id}">Match breakdown</a>
        </div>
      </article>`).join("");
  } catch (err) {
    card.classList.add("hidden");
  }
}

// ------------------------------------------------------------------
// Listings
// ------------------------------------------------------------------

async function loadOpportunities() {
  const list = document.getElementById("opportunity-list");
  list.innerHTML = '<div class="state-box"><div class="spinner"></div><p>Loading opportunities...</p></div>';
  const params = new URLSearchParams({ page: currentPage - 1, size: 12 });
  const search = document.getElementById("search-input").value.trim();
  const type = document.getElementById("type-select").value;
  const experience = document.getElementById("experience-select").value;
  if (search) params.set("search", search);
  if (type) params.set("type", type);
  if (experience) params.set("experienceLevel", experience);
  if (document.getElementById("remote-only").checked) params.set("remote", "true");
  if (document.getElementById("eligible-only").checked) params.set("eligible", "true");
  if (document.getElementById("saved-only").checked) params.set("saved", "true");
  params.set("sort", document.getElementById("sort-select").value);

  try {
    const res = await api.get("/api/opportunities?" + params.toString());
    const page = res.data;
    document.getElementById("result-count").textContent =
      `${page.totalElements} opportunity${page.totalElements === 1 ? "" : "s"} found`;
    totalPages = Math.max(1, page.totalPages);
    renderPagination(page);
    if (!page.content || page.content.length === 0) {
      list.innerHTML = '<div class="state-box"><p>No opportunities match your filters.</p></div>';
      return;
    }
    list.innerHTML = page.content.map(cardHtml).join("");
    bindCardActions(list);
  } catch (err) {
    list.innerHTML = `<div class="state-box"><p>${escapeHtml(err.message)}</p></div>`;
  }
}

function cardHtml(o) {
  const deadline = o.applicationDeadline
    ? `<div class="opp-deadline ${o.deadlinePassed ? "deadline-passed" : o.daysRemaining !== null && o.daysRemaining <= 3 ? "deadline-soon" : ""}">
         Deadline ${formatDate(o.applicationDeadline)}${o.deadlinePassed ? " · passed" : o.daysRemaining !== null ? ` · ${o.daysRemaining}d left` : ""}
       </div>`
    : "";
  const salary = o.salaryMin || o.salaryMax
    ? ` · ${salaryText(o)}` : "";
  const badges = [
    o.eligibilityStatus ? `<span class="elig-pill elig-${o.eligibilityStatus.toLowerCase()}">${escapeHtml(o.eligibilityStatus)}</span>` : "",
    o.applied ? `<span class="elig-pill elig-applied">Applied · ${escapeHtml(o.applicationStatus || "")}</span>` : "",
  ].filter(Boolean).join(" ");
  const skills = (o.requiredSkills || []).slice(0, 4).map((s) =>
    `<span class="skill-chip">${escapeHtml(s)}</span>`).join("");
  return `
    <article class="opp-card" data-id="${o.id}">
      <div class="opp-head">
        <a class="opp-title" href="/opportunity-details.html?id=${o.id}">${escapeHtml(o.title)}</a>
        <span class="match-pill match-${pillClass(o.matchScore)}">${o.matchScore ?? "—"}% match</span>
      </div>
      <div class="opp-meta">${TYPE_LABELS[o.type] ?? o.type} · ${escapeHtml(o.companyName || "Open opportunity")} · ${escapeHtml(o.role || "General")} · ${escapeHtml(o.location || (o.remote ? "Remote" : "Location TBD"))}${salary}</div>
      <div class="opp-meta muted">Source: ${escapeHtml(o.source || "INTERNAL")}</div>
      ${badges ? `<div class="opp-badges">${badges}</div>` : ""}
      ${deadline}
      ${skills ? `<div class="skill-row">${skills}</div>` : ""}
      <div class="opp-actions">
        <a class="nav-btn" href="/opportunity-details.html?id=${o.id}">View</a>
        <button class="nav-btn save-btn ${o.saved ? "saved" : ""}" data-id="${o.id}">${o.saved ? "Saved" : "Save"}</button>
      </div>
    </article>`;
}

function bindCardActions(list) {
  list.querySelectorAll(".save-btn").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const id = btn.dataset.id;
      const isSaved = btn.classList.contains("saved");
      try {
        if (isSaved) {
          await api.delete(`/api/opportunities/${id}/save`);
          btn.classList.remove("saved");
          btn.textContent = "Save";
          showToast("Removed from saved");
        } else {
          await api.post(`/api/opportunities/${id}/save`, {});
          btn.classList.add("saved");
          btn.textContent = "Saved";
          showToast("Saved — deadline reminders will be sent");
        }
      } catch (err) {
        showToast(err.message);
      }
    });
  });
}

function renderPagination(page) {
  const el = document.getElementById("pagination");
  if (page.totalPages <= 1) {
    el.classList.add("hidden");
    return;
  }
  el.classList.remove("hidden");
  document.getElementById("page-info").textContent = `Page ${page.number + 1} of ${page.totalPages}`;
  document.getElementById("prev-page").disabled = page.number === 0;
  document.getElementById("next-page").disabled = page.number >= page.totalPages - 1;
}

// ------------------------------------------------------------------
// Helpers
// ------------------------------------------------------------------

function salaryText(o) {
  const fmt = (v) => Number(v).toLocaleString();
  if (o.salaryMin && o.salaryMax) return `${fmt(o.salaryMin)}–${fmt(o.salaryMax)} ${o.currency || ""}`;
  if (o.salaryMin) return `from ${fmt(o.salaryMin)} ${o.currency || ""}`;
  return `up to ${fmt(o.salaryMax)} ${o.currency || ""}`;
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
