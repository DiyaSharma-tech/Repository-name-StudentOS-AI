let currentUnreadFilter = false;
let currentPreferences = null;

async function loadNotifications() {
  const container = document.getElementById("notif-list-container");
  try {
    const url = `/api/notifications?unreadOnly=${currentUnreadFilter}&page=0&size=50`;
    const res = await api.get(url);
    const pageData = res.data;
    if (!pageData || !pageData.content || pageData.content.length === 0) {
      container.innerHTML = `
        <div style="text-align:center; padding:40px 20px; color:#94a3b8; background:#1e293b; border-radius:12px; border:1px solid #334155;">
          <h3>You're all caught up!</h3>
          <p style="margin-top:6px; font-size:0.9rem;">No ${currentUnreadFilter ? 'unread ' : ''}notifications at the moment.</p>
        </div>
      `;
      return;
    }

    container.innerHTML = pageData.content.map(n => renderNotificationCard(n)).join("");
  } catch (err) {
    console.error("Failed to load notifications:", err);
    container.innerHTML = `<p style="color:#f87171;">Failed to load notifications. Please try again.</p>`;
  }
}

function getSafeNotificationUrl(value) {
  if (typeof value !== "string" || !value.trim()) return null;
  const url = value.trim();
  // Only allow same-origin root-relative paths; block protocol-relative URLs,
  // schemes (javascript:, data:, etc.), backslashes and control characters.
  if (!url.startsWith("/") || url.startsWith("//") || url.includes("\\\\") || /[\\u0000-\\u001F\\u007F]/.test(url)) {
    return null;
  }
  try {
    const parsed = new URL(url, window.location.origin);
    if (parsed.origin !== window.location.origin) return null;
    return parsed.pathname + parsed.search + parsed.hash;
  } catch (_) {
    return null;
  }
}

function renderNotificationCard(n) {
  const safeActionUrl = getSafeNotificationUrl(n.actionUrl);
  const priority = n.priority || "NORMAL";
  const badgeClass = `badge-${priority.toLowerCase()}`;
  const unreadClass = n.isRead ? "" : "unread";
  const dateStr = new Date(n.createdAt).toLocaleDateString([], { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' });

  return `
    <div class="notif-card ${unreadClass}">
      <div class="notif-content">
        <div style="display:flex; align-items:center; gap:8px; margin-bottom:4px;">
          <span class="notif-badge ${badgeClass}">${priority}</span>
          <span style="color:#64748b; font-size:0.75rem; font-weight:700;">${n.type || 'SYSTEM'}</span>
        </div>
        <div class="notif-title">${escapeHtml(n.title)}</div>
        <div class="notif-message">${escapeHtml(n.message)}</div>
        <div class="notif-meta">
          <span>🕒 ${dateStr}</span>
        </div>
      </div>
      <div class="notif-actions">
        ${safeActionUrl ? `<a href="${escapeHtml(safeActionUrl)}" class="btn-notif-action" onclick="markAsRead(${n.id})">View</a>` : ''}
        ${!n.isRead ? `<button class="btn-icon-sm" onclick="markAsRead(${n.id})">Mark read</button>` : ''}
        <button class="btn-icon-sm" onclick="deleteNotif(${n.id})">✕</button>
      </div>
    </div>
  `;
}

async function markAsRead(id) {
  try {
    await api.patch(`/api/notifications/${id}/read`);
    await loadNotifications();
  } catch (err) {
    console.warn("Failed to mark notification as read:", err);
  }
}

async function markAllAsRead() {
  try {
    await api.patch(`/api/notifications/read-all`);
    await loadNotifications();
  } catch (err) {
    console.warn("Failed to mark all as read:", err);
  }
}

async function deleteNotif(id) {
  try {
    await api.delete(`/api/notifications/${id}`);
    await loadNotifications();
  } catch (err) {
    console.warn("Failed to delete notification:", err);
  }
}

function setFilter(unreadOnly) {
  currentUnreadFilter = unreadOnly;
  document.getElementById("tab-all").classList.toggle("active", !unreadOnly);
  document.getElementById("tab-unread").classList.toggle("active", unreadOnly);
  loadNotifications();
}

async function openPrefModal() {
  const modal = document.getElementById("pref-modal");
  const container = document.getElementById("pref-items-container");
  modal.style.display = "flex";

  try {
    const res = await api.get("/api/notifications/preferences");
    currentPreferences = res.data || {};

    const items = [
      { key: "opportunityEnabled", label: "Opportunity & Job Alerts", desc: "Deadlines, matching roles, and recommendations" },
      { key: "applicationEnabled", label: "Application Updates", desc: "Shortlists, interviews, and status updates" },
      { key: "communityEnabled", label: "Community & Discussion", desc: "Replies, mentions, and group notices" },
      { key: "newsEnabled", label: "Tech & Career News", desc: "Personalized industry updates" },
      { key: "recommendationEnabled", label: "AI Recommendations", desc: "Skill gaps and personalized daily actions" },
      { key: "aiEnabled", label: "AI Assistant & Copilot", desc: "Analysis completions and report generation" },
      { key: "emailEnabled", label: "Email Notifications", desc: "Summary digest and urgent security alerts" }
    ];

    container.innerHTML = items.map(item => `
      <div class="pref-item">
        <div>
          <strong style="color:#f8fafc; font-size:0.9rem;">${item.label}</strong>
          <p style="color:#94a3b8; font-size:0.8rem; margin:2px 0 0;">${item.desc}</p>
        </div>
        <input type="checkbox" id="pref-${item.key}" ${currentPreferences[item.key] ? 'checked' : ''} style="transform:scale(1.2); cursor:pointer;" />
      </div>
    `).join("");

  } catch (err) {
    console.error("Failed to load preferences:", err);
  }
}

function closePrefModal() {
  document.getElementById("pref-modal").style.display = "none";
}

async function savePreferences() {
  if (!currentPreferences) return;

  const payload = {
    opportunityEnabled: document.getElementById("pref-opportunityEnabled") ? document.getElementById("pref-opportunityEnabled").checked : true,
    applicationEnabled: document.getElementById("pref-applicationEnabled") ? document.getElementById("pref-applicationEnabled").checked : true,
    communityEnabled: document.getElementById("pref-communityEnabled") ? document.getElementById("pref-communityEnabled").checked : true,
    newsEnabled: document.getElementById("pref-newsEnabled") ? document.getElementById("pref-newsEnabled").checked : true,
    recommendationEnabled: document.getElementById("pref-recommendationEnabled") ? document.getElementById("pref-recommendationEnabled").checked : true,
    aiEnabled: document.getElementById("pref-aiEnabled") ? document.getElementById("pref-aiEnabled").checked : true,
    emailEnabled: document.getElementById("pref-emailEnabled") ? document.getElementById("pref-emailEnabled").checked : true,
    pushEnabled: false
  };

  try {
    await api.put("/api/notifications/preferences", payload);
    closePrefModal();
    alert("Notification preferences saved!");
  } catch (err) {
    console.error("Failed to save preferences:", err);
    alert("Failed to save preferences.");
  }
}

function escapeHtml(text) {
  if (!text) return "";
  return text.replace(/[&<>"']/g, function(m) {
    return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#039;' };
  });
}

(async function init() {
  if (!auth.requireAuthentication()) return;
  await loadNotifications();
})();
