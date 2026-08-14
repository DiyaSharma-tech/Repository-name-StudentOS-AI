const adminRoles = ["SUPER_ADMIN", "ADMIN", "PLACEMENT_ADMIN", "MODERATOR", "CONTENT_MODERATOR"];

if (!auth.requireAuthentication()) {
  // redirected
} else {
  initAdminNews();
}

async function initAdminNews() {
  try {
    const user = await auth.getCurrentUser();
    if (!adminRoles.includes(user.role)) {
      window.location.href = "/news.html";
      return;
    }
    document.getElementById("admin-name").textContent = user.name;
    document.getElementById("admin-role").textContent = user.role.replaceAll("_", " ");
    document.getElementById("logout-button").addEventListener("click", () => auth.logout());
    document.getElementById("menu-button").addEventListener("click", () => document.getElementById("sidebar").classList.toggle("open"));

    setupDialog();
    await Promise.all([loadAnalytics(), loadArticles(), loadSources()]);
  } catch (err) {
    showNotice(err.message, "error");
  }
}

function setupDialog() {
  const dialog = document.getElementById("create-news-dialog");
  document.getElementById("open-create-news-btn").addEventListener("click", () => dialog.showModal());
  document.getElementById("close-create-dialog").addEventListener("click", () => dialog.close());
  document.getElementById("cancel-create-btn").addEventListener("click", () => dialog.close());

  document.getElementById("create-news-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const f = new FormData(e.target);
    try {
      await api.post("/api/admin/news", {
        title: f.get("title"),
        category: f.get("category"),
        sourceName: f.get("sourceName"),
        url: f.get("url"),
        imageUrl: f.get("imageUrl") || null,
        description: f.get("description"),
        content: f.get("content") || null,
        status: "ACTIVE"
      });
      dialog.close();
      e.target.reset();
      showNotice("Article published successfully");
      await Promise.all([loadAnalytics(), loadArticles()]);
    } catch (err) {
      showNotice(err.message, "error");
    }
  });
}

async function loadAnalytics() {
  try {
    const res = await api.get("/api/admin/news/analytics");
    const a = res.data;
    document.getElementById("stat-total").textContent = a.totalArticles;
    document.getElementById("stat-active").textContent = a.activeArticles;
    document.getElementById("stat-reads").textContent = a.totalReads;
    document.getElementById("stat-saves").textContent = a.totalSaves;
  } catch {}
}

async function loadArticles() {
  const wrap = document.getElementById("articles-table-wrap");
  try {
    const res = await api.get("/api/admin/news?page=0&size=50");
    const list = res.data.content || [];
    if (!list.length) {
      wrap.innerHTML = '<div class="empty">No news articles found.</div>';
      return;
    }

    wrap.innerHTML = `
      <table>
        <thead><tr><th>ID</th><th>Article</th><th>Category</th><th>Source</th><th>Status</th><th>Stats</th><th>Actions</th></tr></thead>
        <tbody>
          ${list.map((a) => `
            <tr>
              <td>${a.id}</td>
              <td><strong>${esc(a.title)}</strong></td>
              <td><span class="badge">${esc(a.category)}</span></td>
              <td>${esc(a.sourceName)}</td>
              <td><span class="badge ${a.status === 'ACTIVE' ? 'badge-success' : 'badge-warning'}">${esc(a.status || 'ACTIVE')}</span></td>
              <td>Views: ${a.viewCount} · Saves: ${a.saveCount}</td>
              <td class="actions">
                ${a.status === 'ACTIVE' ? `<button class="button warning" onclick="archiveArticle(${a.id})">Archive</button>` : ''}
                <button class="button danger" onclick="removeArticle(${a.id})">Remove</button>
              </td>
            </tr>
          `).join("")}
        </tbody>
      </table>
    `;
  } catch (err) {
    wrap.innerHTML = `<div class="empty">${esc(err.message)}</div>`;
  }
}

async function loadSources() {
  const wrap = document.getElementById("sources-table-wrap");
  try {
    const res = await api.get("/api/admin/news/sources");
    const list = res.data || [];
    wrap.innerHTML = `
      <table>
        <thead><tr><th>ID</th><th>Source Name</th><th>Feed Base URL</th><th>Type</th><th>Status</th><th>Action</th></tr></thead>
        <tbody>
          ${list.map((s) => `
            <tr>
              <td>${s.id}</td>
              <td><strong>${esc(s.name)}</strong></td>
              <td><code>${esc(s.baseUrl)}</code></td>
              <td>${esc(s.sourceType)}</td>
              <td><span class="badge ${s.active ? 'badge-success' : 'badge-warning'}">${s.active ? 'Active' : 'Disabled'}</span></td>
              <td class="actions">
                <button class="button" onclick="toggleSource(${s.id}, ${!s.active})">${s.active ? 'Disable' : 'Enable'}</button>
              </td>
            </tr>
          `).join("")}
        </tbody>
      </table>
    `;
  } catch (err) {
    wrap.innerHTML = `<div class="empty">${esc(err.message)}</div>`;
  }
}

window.archiveArticle = async function(id) {
  try {
    await api.post(`/api/admin/news/${id}/archive`, {});
    showNotice(`Article #${id} archived`);
    await Promise.all([loadAnalytics(), loadArticles()]);
  } catch (err) {
    showNotice(err.message, "error");
  }
};

window.removeArticle = async function(id) {
  if (!confirm("Are you sure you want to remove this article?")) return;
  try {
    await api.post(`/api/admin/news/${id}/remove`, {});
    showNotice(`Article #${id} removed`);
    await Promise.all([loadAnalytics(), loadArticles()]);
  } catch (err) {
    showNotice(err.message, "error");
  }
};

window.toggleSource = async function(id, active) {
  try {
    await api.put(`/api/admin/news/sources/${id}/toggle?active=${active}`, {});
    showNotice("News source status updated");
    await loadSources();
  } catch (err) {
    showNotice(err.message, "error");
  }
};

function showNotice(text, type = "success") {
  const n = document.getElementById("notice");
  n.textContent = text;
  n.className = `notice ${type} show`;
  clearTimeout(showNotice._t);
  showNotice._t = setTimeout(() => n.className = "notice", 4000);
}

function esc(s) {
  return String(s ?? "").replace(/[&<>"']/g, (c) => ({
    "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;",
  }[c]));
}
