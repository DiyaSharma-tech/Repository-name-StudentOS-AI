if (!auth.requireAuthentication()) {
  // redirected
} else {
  initSavedNews();
}

let currentPage = 0;
let totalPages = 1;

function initSavedNews() {
  document.getElementById("logout-btn")?.addEventListener("click", () => auth.logout());
  loadSavedArticles();
}

async function loadSavedArticles() {
  const container = document.getElementById("saved-news-list");
  container.innerHTML = '<div class="state-box"><div class="spinner"></div><p>Loading your saved articles...</p></div>';

  try {
    const res = await api.get(`/api/news/saved?page=${currentPage}&size=10`);
    const pageData = res.data;
    const articles = pageData.content || [];
    totalPages = pageData.totalPages || 1;

    if (articles.length === 0) {
      container.innerHTML = `
        <div class="state-box">
          <p>You haven't saved any articles yet.</p>
          <a class="nav-btn primary-btn" href="/news.html" style="margin-top: 10px; display: inline-block;">Browse News Feed</a>
        </div>
      `;
      renderPagination();
      return;
    }

    container.innerHTML = articles.map((a) => {
      const catLabel = (a.category || "TECHNOLOGY").replace("_", " ");
      return `
        <div class="news-card">
          <div class="news-card-body">
            <div class="news-card-meta">
              <span class="category-badge">${escapeHtml(catLabel)}</span>
              <span>${escapeHtml(a.sourceName)}</span>
              <span>·</span>
              <span>${formatDate(a.publishedAt)}</span>
            </div>
            <a class="news-card-title" href="/news-details.html?id=${a.id}">${escapeHtml(a.title)}</a>
            <div class="news-card-desc">${escapeHtml(a.description || a.summary || "")}</div>
            <div class="news-card-foot">
              <a class="nav-btn" href="/news-details.html?id=${a.id}">Read & Summary &rarr;</a>
              <button class="nav-btn danger-btn" onclick="removeSaved(${a.id})">Remove</button>
            </div>
          </div>
        </div>
      `;
    }).join("");

    renderPagination();
  } catch (err) {
    container.innerHTML = `<div class="state-box"><p>${escapeHtml(err.message)}</p></div>`;
  }
}

function renderPagination() {
  const container = document.getElementById("saved-pagination");
  if (totalPages <= 1) {
    container.innerHTML = "";
    return;
  }

  container.innerHTML = `
    <button class="nav-btn" ${currentPage === 0 ? "disabled" : ""} onclick="changeSavedPage(${currentPage - 1})">&larr; Previous</button>
    <span class="muted" style="align-self: center; font-size: 0.9rem;">Page ${currentPage + 1} of ${totalPages}</span>
    <button class="nav-btn" ${currentPage >= totalPages - 1 ? "disabled" : ""} onclick="changeSavedPage(${currentPage + 1})">Next &rarr;</button>
  `;
}

window.changeSavedPage = function(page) {
  currentPage = Math.max(0, Math.min(page, totalPages - 1));
  loadSavedArticles();
  window.scrollTo({ top: 0, behavior: "smooth" });
};

window.removeSaved = async function(articleId) {
  try {
    await api.delete(`/api/news/${articleId}/save`);
    showToast("Removed from saved articles");
    await loadSavedArticles();
  } catch (err) {
    showToast(err.message || "Failed to remove");
  }
};

function formatDate(iso) {
  if (!iso) return "—";
  try {
    return new Date(iso).toLocaleDateString(undefined, { month: "short", day: "numeric" });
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
