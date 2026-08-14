let currentPage = 0;
const pageSize = 15;
let currentFilter = "";

async function loadTimeline() {
  const container = document.getElementById("timeline-container");
  try {
    let url = `/api/activity/me?page=${currentPage}&size=${pageSize}`;
    if (currentFilter) {
      url += `&eventType=${encodeURIComponent(currentFilter)}`;
    }
    const res = await api.get(url);
    const pageData = res.data;
    if (!pageData || !pageData.content || pageData.content.length === 0) {
      container.innerHTML = `<div style="text-align:center; padding:40px 20px; color:#94a3b8; background:#1e293b; border-radius:12px; border:1px solid #334155;">
        <h3>No activity events found</h3>
        <p style="margin-top:6px; font-size:0.9rem;">Start exploring opportunities, reading news, and participating in communities!</p>
      </div>`;
      document.getElementById("pagination-controls").style.display = "none";
      return;
    }

    // Group items by Today, Yesterday, and Earlier
    const today = new Date().toDateString();
    const yesterday = new Date(Date.now() - 86400000).toDateString();

    const groups = {
      Today: [],
      Yesterday: [],
      Earlier: []
    };

    pageData.content.forEach(item => {
      const itemDate = new Date(item.createdAt).toDateString();
      if (itemDate === today) {
        groups.Today.push(item);
      } else if (itemDate === yesterday) {
        groups.Yesterday.push(item);
      } else {
        groups.Earlier.push(item);
      }
    });

    let html = "";
    for (const [groupName, items] of Object.entries(groups)) {
      if (items.length === 0) continue;
      html += `<div class="timeline-section">
        <div class="timeline-date-heading">📅 ${groupName}</div>
        <div class="timeline-list">
          ${items.map(item => renderActivityCard(item)).join("")}
        </div>
      </div>`;
    }

    container.innerHTML = html;

    // Update Pagination
    const paginationBar = document.getElementById("pagination-controls");
    if (pageData.totalPages > 1) {
      paginationBar.style.display = "flex";
      document.getElementById("page-indicator").textContent = `Page ${pageData.number + 1} of ${pageData.totalPages}`;
      document.getElementById("prev-btn").disabled = pageData.first;
      document.getElementById("next-btn").disabled = pageData.last;
    } else {
      paginationBar.style.display = "none";
    }

  } catch (err) {
    console.error("Failed to load activity timeline:", err);
    container.innerHTML = `<p style="color:#f87171;">Failed to load activity records. Please refresh the page.</p>`;
  }
}

function renderActivityCard(item) {
  const type = item.eventType || "ACTION";
  let badgeClass = "badge-viewed";
  if (type.includes("APPLIED") || type.includes("COMPLETED")) badgeClass = "badge-applied";
  else if (type.includes("CODING")) badgeClass = "badge-coding";
  else if (type.includes("INTERVIEW")) badgeClass = "badge-interview";
  else if (type.includes("COMMUNITY")) badgeClass = "badge-community";

  const timeStr = new Date(item.createdAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });

  return `
    <div class="timeline-card">
      <div>
        <span class="timeline-icon-badge ${badgeClass}">${formatEventType(type)}</span>
        <h4 style="color:#f8fafc; font-size:1rem; margin:2px 0 4px;">${escapeHtml(item.title || type)}</h4>
        <p style="color:#94a3b8; font-size:0.8rem; margin:0;">${item.entityType ? item.entityType + ' #' + (item.entityId || '') : ''}</p>
      </div>
      <div style="color:#64748b; font-size:0.85rem; font-weight:600; text-align:right;">
        ${timeStr}
      </div>
    </div>
  `;
}

function formatEventType(type) {
  return type.replace(/_/g, " ");
}

function filterActivity() {
  currentFilter = document.getElementById("event-type-filter").value;
  currentPage = 0;
  loadTimeline();
}

function changePage(delta) {
  currentPage += delta;
  loadTimeline();
}

function escapeHtml(text) {
  if (!text) return "";
  return text.replace(/[&<>"']/g, function(m) {
    return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#039;' }[m];
  });
}

(async function init() {
  if (!auth.requireAuthentication()) return;
  await loadTimeline();
})();
