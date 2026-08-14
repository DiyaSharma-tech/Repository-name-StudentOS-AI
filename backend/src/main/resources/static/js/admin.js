const adminState = { user: null, view: "dashboard", page: 0, filter: "", search: "", moderationType: "posts", analyticsArea: "user-growth" };
const adminRoles = ["SUPER_ADMIN", "ADMIN", "MODERATOR", "PLACEMENT_ADMIN", "CONTENT_MODERATOR"];
const content = document.getElementById("admin-content");
const title = document.getElementById("view-title");
const notice = document.getElementById("notice");
const dialog = document.getElementById("admin-dialog");

function esc(value) {
  return String(value ?? "").replace(/[&<>"']/g, (char) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#039;" })[char]);
}
function status(value) { const text = String(value || "UNKNOWN"); return `<span class="status ${text.toLowerCase()}">${esc(text.replaceAll("_", " "))}</span>`; }
function fmt(value) { return value ? new Date(value).toLocaleString() : "-"; }
function number(value) { return Number(value || 0).toLocaleString(); }
function showNotice(message, type = "success") { notice.textContent = message; notice.className = `notice ${type}`; clearTimeout(showNotice.timer); showNotice.timer = setTimeout(() => { notice.className = "notice"; }, 4500); }
function loading() { content.innerHTML = '<div class="loading">Loading platform data...</div>'; }
function query(params) { const q = new URLSearchParams(); Object.entries(params).forEach(([k, v]) => { if (v !== "" && v != null) q.set(k, v); }); return q.toString(); }
function pageData(response) { return response.data || { content: [], totalPages: 0, totalElements: 0, number: 0 }; }
function pager(page, view) { return `<div class="pager"><span>${number(page.totalElements)} records</span><button class="button" data-action="page" data-view="${view}" data-page="${Math.max(0, page.number - 1)}" ${page.first ? "disabled" : ""}>Previous</button><button class="button" data-action="page" data-view="${view}" data-page="${page.number + 1}" ${page.last ? "disabled" : ""}>Next</button></div>`; }
function table(headers, rows) { return `<div class="table-wrap"><table><thead><tr>${headers.map((h) => `<th>${esc(h)}</th>`).join("")}</tr></thead><tbody>${rows || `<tr><td colspan="${headers.length}" class="empty">No records found</td></tr>`}</tbody></table></div>`; }

async function request(path, options) {
  try { return await api.request(path, options); }
  catch (error) { showNotice(error.message, "error"); throw error; }
}

async function loadView(view) {
  adminState.view = view; adminState.page = 0; adminState.search = ""; adminState.filter = "";
  document.querySelectorAll(".nav-item").forEach((item) => item.classList.toggle("active", item.dataset.view === view));
  title.textContent = ({ dashboard: "Dashboard", users: "User Management", communities: "Communities", moderation: "Content Moderation", reports: "Reports", opportunities: "Opportunities", placements: "Placements", announcements: "Announcements", analytics: "Analytics", audit: "Audit Logs", settings: "Platform Settings" })[view] || view;
  document.getElementById("sidebar").classList.remove("open"); loading();
  try {
    if (view === "dashboard") await renderDashboard();
    if (view === "users") await renderUsers();
    if (view === "communities") await renderCommunities();
    if (view === "moderation") await renderModeration();
    if (view === "reports") await renderReports();
    if (view === "opportunities") await renderOpportunities();
    if (view === "placements") window.location.href = "/placement-admin.html";
    if (view === "announcements") await renderAnnouncements();
    if (view === "notifications") await renderNotifications();
    if (view === "analytics") await renderAnalytics();
    if (view === "audit") await renderAudit();
    if (view === "settings") await renderSettings();
  } catch { if (content.querySelector(".loading")) content.innerHTML = '<div class="empty">Unable to load this view.</div>'; }
}

async function renderDashboard() {
  const d = (await request("/api/admin/dashboard")).data;
  const metrics = [["Total Users", d.totalUsers, "blue"], ["Active Users", d.activeUsers, "green"], ["Suspended Users", d.suspendedUsers, "red"], ["Students", d.students, "blue"], ["Alumni", d.alumni, "green"], ["Mentors", d.mentors, "amber"], ["Communities", d.communities, "blue"], ["Posts", d.posts, "green"], ["Pending Reports", d.pendingReports, "red"], ["Active Opportunities", d.activeOpportunities, "amber"], ["Applications", d.applications, "blue"], ["Placed Students", d.placedStudents, "green"]];
  content.innerHTML = `<div class="metric-grid">${metrics.map(([label, value, tone]) => `<div class="metric ${tone}"><span>${label}</span><strong>${number(value)}</strong></div>`).join("")}</div><div class="split"><section class="panel"><h2>Platform Overview</h2><div class="chart">${metrics.slice(0, 8).map(([label, value]) => `<div class="bar-item"><span class="bar-value">${number(value)}</span><div class="bar" style="height:${Math.max(4, Math.min(160, Number(value) * 6))}px"></div><span>${esc(label)}</span></div>`).join("")}</div></section><section class="panel"><h2>Recent Administrative Activity</h2><div class="activity-list">${(d.recentActivity || []).map((a) => `<div class="activity"><strong>${esc(a.action.replaceAll("_", " "))}</strong><span>${esc(a.description)} · ${fmt(a.createdAt)}</span></div>`).join("") || '<div class="empty">No administrative activity</div>'}</div></section></div>`;
}

async function renderUsers() {
  const p = pageData(await request(`/api/admin/users?${query({ search: adminState.search, status: adminState.filter, page: adminState.page, size: 20 })}`));
  const rows = p.content.map((u) => `<tr><td>${u.id}</td><td><strong>${esc(u.name)}</strong><br><span>${esc(u.email)}</span></td><td>${esc(u.phone)}</td><td>${status(u.role)}</td><td>${status(u.status)}</td><td>${fmt(u.lastLoginAt)}</td><td class="actions"><button class="button" data-action="user-detail" data-id="${u.id}">View</button>${u.id !== adminState.user.id ? (u.status === "ACTIVE" ? `<button class="button warning" data-action="user-suspend" data-id="${u.id}">Suspend</button>` : `<button class="button success" data-action="user-restore" data-id="${u.id}">Restore</button>`) : ""}${adminState.user.role === "SUPER_ADMIN" && u.id !== adminState.user.id ? `<button class="button" data-action="user-role" data-id="${u.id}">Role</button>` : ""}</td></tr>`).join("");
  content.innerHTML = `<div class="toolbar"><input class="search" id="user-search" value="${esc(adminState.search)}" placeholder="Search name, email, or phone"><select id="user-status"><option value="">All statuses</option>${["ACTIVE","INACTIVE","SUSPENDED","DEACTIVATED","BANNED"].map((s) => `<option ${adminState.filter === s ? "selected" : ""}>${s}</option>`).join("")}</select><button class="button primary" data-action="user-filter">Search</button></div>${table(["ID", "User", "Phone", "Role", "Status", "Last login", "Actions"], rows)}${pager(p, "users")}`;
}

async function renderCommunities() {
  const p = pageData(await request(`/api/admin/communities?${query({ search: adminState.search, status: adminState.filter, page: adminState.page, size: 20 })}`));
  const rows = p.content.map((c) => `<tr><td>${c.id}</td><td><strong>${esc(c.name)}</strong><br><span>${esc(c.category)}</span></td><td>${esc(c.owner)}</td><td>${number(c.members)}</td><td>${number(c.posts)}</td><td>${number(c.reports)}</td><td>${status(c.status)}</td><td class="actions">${c.status === "SUSPENDED" ? `<button class="button success" data-action="community-restore" data-id="${c.id}">Restore</button>` : `<button class="button warning" data-action="community-suspend" data-id="${c.id}">Suspend</button>`}</td></tr>`).join("");
  content.innerHTML = `<div class="toolbar"><input class="search" id="community-search" value="${esc(adminState.search)}" placeholder="Search communities"><select id="community-status"><option value="">All statuses</option><option>ACTIVE</option><option>SUSPENDED</option><option>ARCHIVED</option></select><button class="button primary" data-action="community-filter">Search</button></div>${table(["ID", "Community", "Owner", "Members", "Posts", "Reports", "Status", "Actions"], rows)}${pager(p, "communities")}`;
}

async function renderModeration() {
  const type = adminState.moderationType;
  const p = pageData(await request(`/api/admin/${type}?page=${adminState.page}&size=20`));
  let rows, headers;
  if (type === "posts") { headers = ["ID","Author","Content","Type","Reports","Status","Actions"]; rows = p.content.map((x) => `<tr><td>${x.id}</td><td>${esc(x.author)}</td><td>${esc(x.content).slice(0,180)}</td><td>${esc(x.type)}</td><td>${x.reports}</td><td>${status(x.hidden ? "HIDDEN" : "ACTIVE")}</td><td class="actions">${x.hidden ? `<button class="button success" data-action="post-restore" data-id="${x.id}">Restore</button>` : `<button class="button warning" data-action="post-hide" data-id="${x.id}">Hide</button>`}<button class="button danger" data-action="post-remove" data-id="${x.id}">Remove</button></td></tr>`).join(""); }
  else { headers = ["ID","Post","Author","Content","Reports","Status","Actions"]; rows = p.content.map((x) => `<tr><td>${x.id}</td><td>${x.postId}</td><td>${esc(x.author)}</td><td>${esc(x.content).slice(0,180)}</td><td>${x.reports}</td><td>${status(x.hidden ? "HIDDEN" : "ACTIVE")}</td><td class="actions">${x.hidden ? `<button class="button success" data-action="comment-restore" data-id="${x.id}">Restore</button>` : `<button class="button warning" data-action="comment-hide" data-id="${x.id}">Hide</button>`}<button class="button danger" data-action="comment-remove" data-id="${x.id}">Remove</button></td></tr>`).join(""); }
  content.innerHTML = `<div class="toolbar"><button class="button ${type === "posts" ? "primary" : ""}" data-action="moderation-type" data-type="posts">Posts</button><button class="button ${type === "comments" ? "primary" : ""}" data-action="moderation-type" data-type="comments">Comments</button></div>${table(headers, rows)}${pager(p, "moderation")}`;
}

async function renderReports() {
  const p = pageData(await request(`/api/admin/reports?${query({ status: adminState.filter, page: adminState.page, size: 20 })}`));
  const rows = p.content.map((r) => `<tr><td>${r.id}</td><td>${esc(r.reporter)}</td><td>${esc(r.targetType)} #${r.targetId}</td><td>${esc(r.reason)}</td><td>${status(r.status)}</td><td>${fmt(r.createdAt)}</td><td class="actions">${["OPEN","ESCALATED"].includes(r.status) ? `<button class="button" data-action="report-review" data-id="${r.id}">Review</button>` : ""}${!["RESOLVED","REJECTED","DISMISSED"].includes(r.status) ? `<button class="button primary" data-action="report-resolve" data-id="${r.id}">Resolve</button>` : ""}</td></tr>`).join("");
  content.innerHTML = `<div class="toolbar"><select id="report-status"><option value="">All statuses</option>${["OPEN","UNDER_REVIEW","RESOLVED","REJECTED","ESCALATED"].map((s) => `<option ${adminState.filter === s ? "selected" : ""}>${s}</option>`).join("")}</select><button class="button primary" data-action="report-filter">Filter</button></div>${table(["ID","Reporter","Target","Reason","Status","Created","Actions"], rows)}${pager(p, "reports")}`;
}

async function renderOpportunities() {
  const p = pageData(await request(`/api/admin/opportunities?${query({ status: adminState.filter, page: adminState.page, size: 20 })}`));
  const rows = p.content.map((o) => `<tr><td>${o.id}</td><td><strong>${esc(o.title)}</strong><br><span>${esc(o.role)}</span></td><td>${esc(o.location)}</td><td>${status(o.status)}</td><td>${fmt(o.deadline)}</td><td><button class="button" data-action="opportunity-apps" data-id="${o.id}">${number(o.applications)} View</button></td><td class="actions">${o.status === "DRAFT" ? `<button class="button success" data-action="opportunity-publish" data-id="${o.id}">Publish</button>` : ""}${o.status === "ACTIVE" ? `<button class="button warning" data-action="opportunity-close" data-id="${o.id}">Close</button>` : ""}<button class="button" data-action="opportunity-archive" data-id="${o.id}">Archive</button></td></tr>`).join("");
  content.innerHTML = `<div class="section-header"><div class="toolbar"><select id="opportunity-status"><option value="">All statuses</option>${["DRAFT","ACTIVE","CLOSED","EXPIRED","ARCHIVED"].map((s) => `<option ${adminState.filter === s ? "selected" : ""}>${s}</option>`).join("")}</select><button class="button" data-action="opportunity-filter">Filter</button></div><button class="button primary" data-action="opportunity-create">Create Opportunity</button></div>${table(["ID","Opportunity","Location","Status","Deadline","Applications","Actions"], rows)}${pager(p, "opportunities")}`;
}

async function renderAnnouncements() {
  const p = pageData(await request(`/api/admin/announcements?page=${adminState.page}&size=20`));
  const rows = p.content.map((a) => `<tr><td>${a.id}</td><td><strong>${esc(a.title)}</strong><br><span>${esc(a.type)}</span></td><td>${esc(a.targetAudience)}</td><td>${status(a.status)}</td><td>${fmt(a.publishedAt || a.createdAt)}</td><td class="actions">${a.status === "DRAFT" ? `<button class="button success" data-action="announcement-publish" data-id="${a.id}">Publish</button>` : ""}${a.status !== "ARCHIVED" ? `<button class="button" data-action="announcement-archive" data-id="${a.id}">Archive</button>` : ""}</td></tr>`).join("");
  content.innerHTML = `<div class="split"><section><div class="section-header"><h2>Announcements</h2></div>${table(["ID","Announcement","Audience","Status","Date","Actions"], rows)}${pager(p, "announcements")}</section><section class="panel"><h2>New Announcement</h2><form id="announcement-form" class="form-grid"><label class="wide">Title<input name="title" maxlength="180" required></label><label>Type<select name="type"><option>GENERAL</option><option>PLACEMENT</option><option>MAINTENANCE</option><option>COMMUNITY</option><option>ACADEMIC</option><option>IMPORTANT</option></select></label><label>Audience<select name="targetAudience"><option>ALL_USERS</option><option>STUDENTS</option><option>ALUMNI</option><option>MENTORS</option><option>ADMINS</option></select></label><label class="wide">Content<textarea name="content" required></textarea></label><button class="button primary" type="submit">Save Draft</button></form></section></div>`;
}

async function renderNotifications() {
  content.innerHTML = `
    <div class="split">
      <section class="panel">
        <h2>📢 Send Broadcast Platform Notification</h2>
        <form id="broadcast-notification-form" class="form-grid">
          <label class="wide">Notification Title
            <input name="title" maxlength="180" placeholder="e.g., Campus Placement Drive Announcement" required>
          </label>
          <label>Target Audience
            <select name="audience" required>
              <option value="ALL_USERS">All Users (Students + Staff)</option>
              <option value="STUDENTS" selected>Students Only</option>
              <option value="ADMINS">Administrators & Staff</option>
              <option value="TEACHERS">Teachers</option>
            </select>
          </label>
          <label>Optional Reference ID
            <input type="number" name="referenceId" placeholder="e.g. Opportunity or Post ID">
          </label>
          <label class="wide">Notification Message Body
            <textarea name="message" rows="5" maxlength="5000" placeholder="Detailed notification message text..." required></textarea>
          </label>
          <button class="button primary" type="submit">Broadcast Notification</button>
        </form>
      </section>
      <section class="panel">
        <h2>ℹ️ Broadcast Safety & Compliance</h2>
        <p style="color: #94a3b8; font-size: 0.9rem; line-height: 1.6;">
          • Notifications sent here will be delivered directly to the notification inbox of all targeted active accounts.<br><br>
          • Every broadcast notification is permanently recorded in the administrative <strong>Audit Logs</strong>.<br><br>
          • Please verify audience selection before sending to prevent unnecessary message delivery.
        </p>
      </section>
    </div>
  `;
}

async function renderAnalytics() {
  const a = (await request(`/api/admin/analytics/${adminState.analyticsArea}`)).data;
  const metrics = Object.entries(a.totals || {});
  const max = Math.max(1, ...(a.series || []).map((x) => Number(x.value || 0)));
  content.innerHTML = `<div class="toolbar"><select id="analytics-area">${["overview","user-growth","users","opportunities","applications","communities","ai","placements","reports"].map((x) => `<option value="${x}" ${adminState.analyticsArea === x ? "selected" : ""}>${x.replaceAll("-", " ")}</option>`).join("")}</select><button class="button primary" data-action="analytics-load">Load</button></div><div class="metric-grid">${metrics.map(([k,v], i) => `<div class="metric ${["blue","green","amber","red"][i % 4]}"><span>${esc(k.replace(/([A-Z])/g, " $1"))}</span><strong>${typeof v === "number" ? number(v) : esc(v)}</strong></div>`).join("")}</div><section class="panel"><h2>Trend & Distribution</h2><div class="chart">${(a.series || []).map((x) => `<div class="bar-item"><span class="bar-value">${number(x.value)}</span><div class="bar" style="height:${Math.max(4, Number(x.value || 0) / max * 170)}px"></div><span>${esc(x.label)}</span></div>`).join("") || '<div class="empty">No trend data available</div>'}</div></section>`;
}

async function renderAudit() {
  const p = pageData(await request(`/api/admin/audit-logs?${query({ search: adminState.search, page: adminState.page, size: 25 })}`));
  const rows = p.content.map((a) => `<tr><td>${a.id}</td><td>${a.actorId}<br><span>${esc(a.actorRole)}</span></td><td><strong>${esc(a.action)}</strong></td><td>${esc(a.targetType)} ${a.targetId || ""}</td><td>${esc(a.description)}</td><td>${fmt(a.createdAt)}</td></tr>`).join("");
  content.innerHTML = `<div class="toolbar"><input class="search" id="audit-search" value="${esc(adminState.search)}" placeholder="Search action or description"><button class="button primary" data-action="audit-filter">Search</button></div>${table(["ID","Administrator","Action","Target","Description","Timestamp"], rows)}${pager(p, "audit")}`;
}

async function renderSettings() {
  const list = (await request("/api/admin/settings")).data;
  const rows = list.map((s) => `<tr><td><strong>${esc(s.key)}</strong></td><td>${esc(s.value)}</td><td>${esc(s.description)}</td><td>${fmt(s.updatedAt)}</td><td><button class="button" data-action="setting-edit" data-key="${esc(s.key)}" data-value="${esc(s.value)}">Edit</button></td></tr>`).join("");
  content.innerHTML = `<div class="section-header"><h2>Platform Settings</h2><button class="button primary" data-action="setting-create">Add Setting</button></div>${table(["Key","Value","Description","Updated","Actions"], rows)}`;
}

function openDetails(titleText, values) {
  document.getElementById("dialog-title").textContent = titleText;
  document.getElementById("dialog-content").innerHTML = `<div class="detail-grid">${Object.entries(values).map(([k,v]) => `<div class="detail"><span>${esc(k)}</span><strong>${esc(Array.isArray(v) ? v.join(", ") : v ?? "-")}</strong></div>`).join("")}</div>`;
  dialog.showModal();
}

async function mutate(path, method = "POST", body) { await request(path, { method, body }); showNotice("Administrative action completed"); await loadView(adminState.view); }

content.addEventListener("click", async (event) => {
  const button = event.target.closest("[data-action]"); if (!button) return;
  const action = button.dataset.action; const id = button.dataset.id;
  if (action === "page") { adminState.page = Number(button.dataset.page); await ({ users: renderUsers, communities: renderCommunities, moderation: renderModeration, reports: renderReports, opportunities: renderOpportunities, announcements: renderAnnouncements, audit: renderAudit })[button.dataset.view](); return; }
  if (action === "user-filter") { adminState.search = document.getElementById("user-search").value.trim(); adminState.filter = document.getElementById("user-status").value; adminState.page = 0; await renderUsers(); }
  if (action === "community-filter") { adminState.search = document.getElementById("community-search").value.trim(); adminState.filter = document.getElementById("community-status").value; adminState.page = 0; await renderCommunities(); }
  if (action === "report-filter") { adminState.filter = document.getElementById("report-status").value; adminState.page = 0; await renderReports(); }
  if (action === "opportunity-filter") { adminState.filter = document.getElementById("opportunity-status").value; adminState.page = 0; await renderOpportunities(); }
  if (action === "audit-filter") { adminState.search = document.getElementById("audit-search").value.trim(); adminState.page = 0; await renderAudit(); }
  if (action === "analytics-load") { adminState.analyticsArea = document.getElementById("analytics-area").value; await renderAnalytics(); }
  if (action === "moderation-type") { adminState.moderationType = button.dataset.type; adminState.page = 0; await renderModeration(); }
  if (action === "user-detail") { const d = (await request(`/api/admin/users/${id}`)).data; openDetails(d.user.name, { ID: d.user.id, Email: d.user.email, Phone: d.user.phone, Role: d.user.role, Status: d.user.status, "Account created": fmt(d.user.createdAt), "Last login": fmt(d.user.lastLoginAt), "Profile completion": `${d.profileCompletion}%`, "Career goal": d.careerGoal, "Graduation year": d.graduationYear, Company: d.company, Posts: d.posts, Reports: d.reports, Connections: d.connections, Applications: d.applications, Placement: d.placementStatus }); }
  if (action === "user-suspend") { const reason = prompt("Suspension reason"); if (reason) await mutate(`/api/admin/users/${id}/suspend`, "POST", { reason }); }
  if (action === "user-restore") await mutate(`/api/admin/users/${id}/restore`);
  if (action === "user-role") { const role = prompt("New role: STUDENT, TEACHER, ADMIN, MODERATOR, PLACEMENT_ADMIN, CONTENT_MODERATOR, SUPER_ADMIN"); if (role) await mutate(`/api/admin/users/${id}/roles`, "PUT", { role }); }
  if (action === "community-suspend") { const reason = prompt("Suspension reason"); if (reason) await mutate(`/api/admin/communities/${id}/suspend`, "POST", { reason }); }
  if (action === "community-restore") await mutate(`/api/admin/communities/${id}/restore`);
  if (["post-hide","comment-hide"].includes(action)) { const reason = prompt("Moderation reason"); if (reason) await mutate(`/api/admin/${action.startsWith("post") ? "posts" : "comments"}/${id}/hide`, "POST", { reason }); }
  if (["post-restore","comment-restore"].includes(action)) await mutate(`/api/admin/${action.startsWith("post") ? "posts" : "comments"}/${id}/restore`);
  if (["post-remove","comment-remove"].includes(action) && confirm("Remove this content?")) await mutate(`/api/admin/${action.startsWith("post") ? "posts" : "comments"}/${id}`, "DELETE");
  if (action === "report-review") await mutate(`/api/admin/reports/${id}/review`);
  if (action === "report-resolve") { const resolution = prompt("Action: NO_ACTION, WARNING, CONTENT_HIDDEN, CONTENT_REMOVED, USER_SUSPENDED, USER_BANNED, COMMUNITY_SUSPENDED, ESCALATED", "CONTENT_HIDDEN"); if (resolution) { const notes = prompt("Resolution notes") || ""; await mutate(`/api/admin/reports/${id}/resolve`, "POST", { action: resolution, notes }); } }
  if (["opportunity-publish","opportunity-close","opportunity-archive"].includes(action)) await mutate(`/api/admin/opportunities/${id}/${action.split("-")[1]}`);
  if (action === "opportunity-apps") {
    const res = (await request(`/api/admin/opportunities/${id}/applications`)).data;
    const list = res.content || [];
    document.getElementById("dialog-title").textContent = `Applications for Opportunity #${id}`;
    if (!list.length) {
      document.getElementById("dialog-content").innerHTML = `<div class="empty">No applications submitted for this opportunity yet.</div>`;
    } else {
      document.getElementById("dialog-content").innerHTML = `
        <div class="table-wrap">
          <table>
            <thead><tr><th>Student</th><th>Email</th><th>Match</th><th>Resume</th><th>Status</th><th>Applied</th><th>Action</th></tr></thead>
            <tbody>
              ${list.map(a => `
                <tr>
                  <td><strong>${esc(a.studentName)}</strong></td>
                  <td>${esc(a.studentEmail)}</td>
                  <td><span class="score-pill">${a.matchScore != null ? a.matchScore + '%' : '—'}</span></td>
                  <td>${a.resumeId ? `<a href="/api/resume/${a.resumeId}/file" target="_blank">Resume #${a.resumeId}</a>` : '—'}</td>
                  <td>${status(a.status)}</td>
                  <td>${fmt(a.appliedAt)}</td>
                  <td class="actions">
                    <button class="button primary" data-action="app-status-modal" data-app-id="${a.id}" data-current="${a.status}">Update Status</button>
                  </td>
                </tr>
              `).join("")}
            </tbody>
          </table>
        </div>
      `;
    }
    dialog.showModal();
  }
  if (action === "app-status-modal") {
    const appId = button.dataset.appId;
    const current = button.dataset.current;
    const newStatus = prompt("Update status: APPLIED, UNDER_REVIEW, SHORTLISTED, INTERVIEW, OFFERED, REJECTED", current);
    if (newStatus && newStatus !== current) {
      const notes = prompt("Enter status notes / remarks:") || "";
      await request(`/api/admin/applications/${appId}/status`, { method: "PUT", body: { status: newStatus, notes } });
      showNotice("Application status updated and student notified.");
      dialog.close();
      await renderOpportunities();
    }
  }
  if (action === "announcement-publish") await mutate(`/api/admin/announcements/${id}/publish`);
  if (action === "announcement-archive") await mutate(`/api/admin/announcements/${id}/archive`);
  if (action === "opportunity-create") openOpportunityForm();
  if (["setting-create","setting-edit"].includes(action)) { const key = action === "setting-edit" ? button.dataset.key : prompt("Setting key"); if (!key) return; const value = prompt("Setting value", button.dataset.value || ""); if (value != null) await mutate(`/api/admin/settings/${encodeURIComponent(key)}`, "PUT", { value, description: "Updated from admin panel" }); }
});

content.addEventListener("submit", async (event) => {
  if (event.target.id === "announcement-form") {
    event.preventDefault();
    const f = new FormData(event.target);
    await mutate("/api/admin/announcements", "POST", { title: f.get("title"), content: f.get("content"), type: f.get("type"), targetAudience: f.get("targetAudience") });
  } else if (event.target.id === "broadcast-notification-form") {
    event.preventDefault();
    const f = new FormData(event.target);
    const refId = f.get("referenceId");
    await request("/api/admin/notifications", {
      method: "POST",
      body: {
        title: f.get("title"),
        message: f.get("message"),
        audience: f.get("audience"),
        referenceId: refId ? Number(refId) : null,
        referenceType: "ADMIN_BROADCAST"
      }
    });
    showNotice("Platform broadcast notification dispatched successfully.");
    event.target.reset();
  }
});

function openOpportunityForm() {
  document.getElementById("dialog-title").textContent = "Create Opportunity";
  document.getElementById("dialog-content").innerHTML = `<form id="opportunity-form" class="form-grid"><label class="wide">Title<input name="title" required></label><label>Type<select name="type"><option>JOB</option><option>INTERNSHIP</option><option>HACKATHON</option><option>SCHOLARSHIP</option><option>OTHER</option></select></label><label>Role<input name="role" required></label><label>Location<input name="location" required></label><label>Deadline<input type="datetime-local" name="applicationDeadline" required></label><label class="wide">Application URL<input type="url" name="applicationUrl" placeholder="https://"></label><label class="wide">Description<textarea name="description" required></textarea></label><button class="button primary" type="submit">Create Draft</button></form>`;
  dialog.showModal();
  document.getElementById("opportunity-form").addEventListener("submit", async (event) => { event.preventDefault(); const f = new FormData(event.target); await request("/api/admin/opportunities", { method: "POST", body: { title: f.get("title"), description: f.get("description"), type: f.get("type"), role: f.get("role"), location: f.get("location"), remote: false, applicationUrl: f.get("applicationUrl") || null, applicationDeadline: new Date(f.get("applicationDeadline")).toISOString().slice(0,19) } }); dialog.close(); showNotice("Opportunity draft created"); await renderOpportunities(); });
}

document.getElementById("admin-nav").addEventListener("click", (event) => { const item = event.target.closest(".nav-item"); if (item) loadView(item.dataset.view); });
document.getElementById("menu-button").addEventListener("click", () => document.getElementById("sidebar").classList.toggle("open"));
document.getElementById("logout-button").addEventListener("click", () => auth.logout());

async function checkHealth() {
  try { const h = (await api.get("/api/admin/system/health")).data; const up = h.application === "UP" && h.database === "UP"; document.getElementById("health-dot").className = up ? "up" : ""; document.getElementById("health-text").textContent = up ? "System operational" : "System degraded"; }
  catch { document.getElementById("health-text").textContent = "Health unavailable"; }
}

(async function initializeAdmin() {
  if (!auth.requireAuthentication()) return;
  try {
    adminState.user = await auth.getCurrentUser();
    if (!adminRoles.includes(adminState.user.role)) { window.location.href = "/index.html"; return; }
    document.getElementById("admin-name").textContent = adminState.user.name;
    document.getElementById("admin-role").textContent = adminState.user.role.replaceAll("_", " ");
    document.querySelectorAll("[data-roles]").forEach((element) => { if (!element.dataset.roles.split(",").includes(adminState.user.role)) element.remove(); });
    await Promise.all([loadView("dashboard"), checkHealth()]);
  } catch (error) { showNotice(error.message, "error"); }
})();
