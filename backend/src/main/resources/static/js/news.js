if (!auth.requireAuthentication()) {
  // redirected
} else {
  initNews();
}

let activeCategory = "ALL";
let currentSearch = "";
let currentSort = "latest";
let currentPage = 0;
let totalPages = 1;

function initNews() {
  document.getElementById("logout-btn")?.addEventListener("click", () => auth.logout());

  // Category filters
  document.querySelectorAll(".category-chip").forEach((btn) => {
    btn.addEventListener("click", () => {
      document.querySelectorAll(".category-chip").forEach((b) => b.classList.remove("active"));
      btn.classList.add("active");
      activeCategory = btn.dataset.category;
      currentPage = 0;
      loadFeed();
    });
  });

  // Search input debounced
  const searchInput = document.getElementById("news-search-input");
  let searchTimeout = null;
  searchInput.addEventListener("input", () => {
    clearTimeout(searchTimeout);
    searchTimeout = setTimeout(() => {
      currentSearch = searchInput.value.trim();
      currentPage = 0;
      loadFeed();
    }, 350);
  });

  document.getElementById("search-btn")?.addEventListener("click", () => {
    currentSearch = searchInput.value.trim();
    currentPage = 0;
    loadFeed();
  });

  // Sort selector
  document.getElementById("sort-select")?.addEventListener("change", (e) => {
    currentSort = e.target.value;
    currentPage = 0;
    loadFeed();
  });

  loadRecommended();
  loadFeed();
  loadTrending();
}

async function loadRecommended() {
  const container = document.getElementById("for-you-list");
  try {
    const res = await api.get("/api/news/recommended?limit=4");
    const list = res.data || [];
    if (list.length === 0) {
      document.getElementById("for-you-section").style.display = "none";
      return;
    }
    document.getElementById("for-you-section").style.display = "block";
    container.innerHTML = list.map((item) => renderArticleCard(item.article, item.relevanceScore, item.reason, item.matchingSkills)).join("");
  } catch (err) {
    container.innerHTML = `<div class="state-box"><p>${escapeHtml(err.message)}</p></div>`;
  }
}

async function loadFeed() {
  const container = document.getElementById("latest-list");
  container.innerHTML = '<div class="state-box"><div class="spinner"></div><p>Loading news feed...</p></div>';

  try {
    const catParam = activeCategory !== "ALL" ? `&category=${encodeURIComponent(activeCategory)}` : "";
    const searchParam = currentSearch ? `&search=${encodeURIComponent(currentSearch)}` : "";
    const sortParam = `&sort=${encodeURIComponent(currentSort)}`;
    const pageParam = `&page=${currentPage}&size=10`;

    const res = await api.get(`/api/news?${catParam}${searchParam}${sortParam}${pageParam}`);
    const pageData = res.data;
    const articles = pageData.content || [];
    totalPages = pageData.totalPages || 1;

    if (articles.length === 0) {
      container.innerHTML = `<div class="state-box"><p>No news articles found matching your criteria.</p></div>`;
      renderPagination();
      return;
    }

    container.innerHTML = articles.map((a) => renderArticleCard(a)).join("");
    renderPagination();
  } catch (err) {
    container.innerHTML = `<div class="state-box"><p>${escapeHtml(err.message)}</p></div>`;
  }
}

async function loadTrending() {
  const container = document.getElementById("trending-list");
  try {
    const res = await api.get("/api/news/trending?limit=5");
    const list = res.data || [];
    if (list.length === 0) {
      container.innerHTML = '<p class="muted" style="font-size: 0.85rem;">No trending topics right now.</p>';
      return;
    }
    container.innerHTML = list.map((item) => `
      <div class="trending-item">
        <a class="trending-title" href="/news-details.html?id=${item.article.id}">${escapeHtml(item.article.title)}</a>
        <div class="trending-meta">
          <span>${escapeHtml(item.article.sourceName)}</span>
          <span>·</span>
          <span>Score: ${item.trendingScore}</span>
        </div>
      </div>
    `).join("");
  } catch {
    container.innerHTML = '<p class="muted" style="font-size: 0.85rem;">Trending unavailable.</p>';
  }
}

function renderArticleCard(a, relevanceScore = null, reason = null, matchingSkills = []) {
  const savedClass = a.savedStatus ? "saved" : "";
  const saveLabel = a.savedStatus ? "Saved ★" : "Save ☆";
  const catLabel = (a.category || "TECHNOLOGY").replace("_", " ");

  return `
    <div class="news-card">
      ${a.imageUrl ? `<img class="news-card-img" src="${escapeHtml(a.imageUrl)}" alt="${escapeHtml(a.title)}" loading="lazy" />` : ""}
      <div class="news-card-body">
        <div class="news-card-meta">
          <span class="category-badge">${escapeHtml(catLabel)}</span>
          <span>${escapeHtml(a.sourceName)}</span>
          <span>·</span>
          <span>${formatDate(a.publishedAt)}</span>
          ${a.readStatus ? '<span style="color: #94a3b8;">✓ Read</span>' : ""}
          ${relevanceScore !== null ? `<span class="score-pill" style="margin-left: auto;">Match ${relevanceScore}%</span>` : ""}
        </div>

        <a class="news-card-title" href="/news-details.html?id=${a.id}">${escapeHtml(a.title)}</a>
        <div class="news-card-desc">${escapeHtml(a.description || a.summary || "")}</div>

        ${reason ? `<div class="news-relevance-banner">💡 <strong>Career Insight:</strong> ${escapeHtml(reason)}</div>` : ""}

        <div class="news-card-foot">
          <a class="nav-btn" href="/news-details.html?id=${a.id}">Read & Summary &rarr;</a>
          <div class="news-card-actions">
            <button class="save-btn ${savedClass}" onclick="toggleSave(${a.id}, this)">${saveLabel}</button>
          </div>
        </div>
      </div>
    </div>
  `;
}

function renderPagination() {
  const container = document.getElementById("pagination-controls");
  if (totalPages <= 1) {
    container.innerHTML = "";
    return;
  }

  container.innerHTML = `
    <button class="nav-btn" ${currentPage === 0 ? "disabled" : ""} onclick="changePage(${currentPage - 1})">&larr; Previous</button>
    <span class="muted" style="align-self: center; font-size: 0.9rem;">Page ${currentPage + 1} of ${totalPages}</span>
    <button class="nav-btn" ${currentPage >= totalPages - 1 ? "disabled" : ""} onclick="changePage(${currentPage + 1})">Next &rarr;</button>
  `;
}

window.changePage = function(page) {
  currentPage = Math.max(0, Math.min(page, totalPages - 1));
  loadFeed();
  window.scrollTo({ top: 0, behavior: "smooth" });
};

window.toggleSave = async function(articleId, btn) {
  const isSaved = btn.classList.contains("saved");
  try {
    if (isSaved) {
      await api.delete(`/api/news/${articleId}/save`);
      btn.classList.remove("saved");
      btn.textContent = "Save ☆";
      showToast("Removed from saved articles");
    } else {
      await api.post(`/api/news/${articleId}/save`, {});
      btn.classList.add("saved");
      btn.textContent = "Saved ★";
      showToast("Article saved to your bookmarks");
    }
  } catch (err) {
    showToast(err.message || "Action failed");
  }
};

function formatDate(iso) {
  if (!iso) return "—";
  try {
    const d = new Date(iso);
    return d.toLocaleDateString(undefined, { month: "short", day: "numeric" });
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
