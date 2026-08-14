if (!auth.requireAuthentication()) {
  // redirected
} else {
  initCommunity();
}

let activeCategory = "ALL";
let currentSearch = "";
let currentPage = 0;
let totalPages = 1;

function initCommunity() {
  document.getElementById("logout-btn")?.addEventListener("click", () => auth.logout());

  // Category filter chips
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
  const searchInput = document.getElementById("community-search-input");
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

  // Submit new post
  document.getElementById("submit-post-btn")?.addEventListener("click", publishPost);

  loadFeed();
  loadRecommendedCommunities();
  loadTrendingPosts();
}

async function loadFeed() {
  const container = document.getElementById("posts-feed");
  container.innerHTML = '<div class="state-box"><div class="spinner"></div><p>Loading community discussions...</p></div>';

  try {
    let url = `/api/community/feed?page=${currentPage}&size=10`;
    if (activeCategory !== "ALL") {
      url += `&category=${encodeURIComponent(activeCategory)}`;
    }
    if (currentSearch) {
      const searchRes = await api.get(`/api/community/search?q=${encodeURIComponent(currentSearch)}&page=${currentPage}&size=10`);
      const searchData = searchRes.data;
      const posts = searchData.posts || [];
      totalPages = searchData.pages || 1;
      renderPostsList(posts, container);
      return;
    }

    const res = await api.get(url);
    const pageData = res.data;
    const posts = pageData.content || [];
    totalPages = pageData.totalPages || 1;
    renderPostsList(posts, container);
  } catch (err) {
    container.innerHTML = `<div class="state-box"><p>${escapeHtml(err.message || "Failed to load feed")}</p></div>`;
  }
}

function renderPostsList(posts, container) {
  if (posts.length === 0) {
    container.innerHTML = `
      <div class="state-box">
        <p>No community posts found matching your criteria.</p>
        <p class="muted" style="font-size: 0.85rem;">Be the first to share a question or discussion above!</p>
      </div>
    `;
    renderPagination();
    return;
  }

  container.innerHTML = posts.map((p) => renderPostCard(p)).join("");
  renderPagination();
}

function renderPostCard(p) {
  const isQuestion = p.postType === "QUESTION";
  const badgeClass = isQuestion ? "question" : (p.postType === "PROJECT" ? "project" : "");
  const likeClass = p.isLiked ? "active" : "";
  const saveClass = p.isSaved ? "saved" : "";

  return `
    <div class="post-card">
      <div class="post-header">
        <div class="post-author-meta">
          <div class="author-avatar">${escapeHtml(p.authorName ? p.authorName.charAt(0).toUpperCase() : "S")}</div>
          <div class="author-info">
            <a class="author-name" href="/public-profile.html?id=${p.userId}">${escapeHtml(p.authorName || "Student")}</a>
            <span class="author-headline">${escapeHtml(p.authorHeadline || "Software Engineering Enthusiast")} · ${formatDate(p.createdAt)}</span>
          </div>
        </div>
        <div style="display: flex; gap: 8px; align-items: center;">
          ${p.communityName ? `<span class="muted" style="font-size: 0.8rem;">in ${escapeHtml(p.communityName)}</span>` : ""}
          <span class="post-type-badge ${badgeClass}">${escapeHtml(p.postType)}</span>
        </div>
      </div>

      ${p.title ? `<a class="post-title" href="/post.html?id=${p.id}">${escapeHtml(p.title)}</a>` : ""}
      <div class="post-content">${escapeHtml(p.content)}</div>

      <div class="post-footer">
        <button class="action-btn ${likeClass}" onclick="toggleLike(${p.id}, this)">
          ♥ <span>${p.likeCount || 0}</span>
        </button>
        <a class="action-btn" href="/post.html?id=${p.id}">
          💬 <span>${p.commentCount || 0} comments</span>
        </a>
        ${isQuestion ? `
          <a class="action-btn" href="/post.html?id=${p.id}" style="color: ${p.hasAcceptedAnswer ? '#4ade80' : '#facc15'};">
            ${p.hasAcceptedAnswer ? '✓ Solved' : '❓ ' + (p.answerCount || 0) + ' answers'}
          </a>
        ` : ""}
        <button class="action-btn ${saveClass}" onclick="toggleSavePost(${p.id}, this)" style="margin-left: auto;">
          🔖 ${p.isSaved ? 'Saved' : 'Save'}
        </button>
      </div>
    </div>
  `;
}

async function publishPost() {
  const titleInput = document.getElementById("new-post-title");
  const contentInput = document.getElementById("new-post-content");
  const typeSelect = document.getElementById("new-post-type");
  const btn = document.getElementById("submit-post-btn");

  const title = titleInput.value.trim();
  const content = contentInput.value.trim();
  const postType = typeSelect.value;

  if (!content) {
    showToast("Please write some content for your post.");
    return;
  }

  btn.disabled = true;
  try {
    await api.post("/api/community/posts", {
      title: title || null,
      content: content,
      postType: postType,
      visibility: "PUBLIC"
    });
    titleInput.value = "";
    contentInput.value = "";
    showToast("Post published successfully!");
    currentPage = 0;
    await loadFeed();
  } catch (err) {
    showToast(err.message || "Failed to publish post.");
  } finally {
    btn.disabled = false;
  }
}

async function loadRecommendedCommunities() {
  const container = document.getElementById("recommended-communities-list");
  try {
    const res = await api.get("/api/communities/recommended?limit=4");
    const list = res.data || [];
    if (list.length === 0) {
      container.innerHTML = '<p class="muted" style="font-size: 0.85rem;">No recommendations available.</p>';
      return;
    }
    container.innerHTML = list.map((item) => `
      <div style="padding: 10px 0; border-bottom: 1px solid rgba(255,255,255,0.05); display: flex; flex-direction: column; gap: 4px;">
        <div style="display: flex; justify-content: space-between; align-items: center;">
          <a href="/community-details.html?id=${item.community.id}" style="font-weight: 600; color: #f8fafc; font-size: 0.9rem; text-decoration: none;">${escapeHtml(item.community.name)}</a>
          <span class="score-pill" style="font-size: 0.75rem;">${item.relevanceScore}% fit</span>
        </div>
        <span class="muted" style="font-size: 0.78rem;">${escapeHtml(item.reason)}</span>
      </div>
    `).join("");
  } catch {
    container.innerHTML = '<p class="muted" style="font-size: 0.85rem;">Communities unavailable.</p>';
  }
}

async function loadTrendingPosts() {
  const container = document.getElementById("trending-posts-list");
  try {
    const res = await api.get("/api/community/trending?limit=4");
    const list = res.data || [];
    if (list.length === 0) {
      container.innerHTML = '<p class="muted" style="font-size: 0.85rem;">No trending discussions.</p>';
      return;
    }
    container.innerHTML = list.map((item) => `
      <div style="padding: 8px 0; border-bottom: 1px solid rgba(255,255,255,0.05); display: flex; flex-direction: column; gap: 2px;">
        <a href="/post.html?id=${item.post.id}" style="font-size: 0.88rem; font-weight: 600; color: #f8fafc; text-decoration: none;">
          ${escapeHtml(item.post.title || item.post.content.substring(0, 60))}
        </a>
        <span class="muted" style="font-size: 0.78rem;">♥ ${item.post.likeCount} · 💬 ${item.post.commentCount} replies</span>
      </div>
    `).join("");
  } catch {
    container.innerHTML = '<p class="muted" style="font-size: 0.85rem;">Trending unavailable.</p>';
  }
}

window.toggleLike = async function(postId, btn) {
  const isLiked = btn.classList.contains("active");
  const countSpan = btn.querySelector("span");
  let count = parseInt(countSpan.textContent, 10) || 0;

  try {
    if (isLiked) {
      await api.delete(`/api/posts/${postId}/like`);
      btn.classList.remove("active");
      countSpan.textContent = Math.max(0, count - 1);
    } else {
      await api.post(`/api/posts/${postId}/like`, {});
      btn.classList.add("active");
      countSpan.textContent = count + 1;
    }
  } catch (err) {
    showToast(err.message || "Action failed.");
  }
};

window.toggleSavePost = async function(postId, btn) {
  const isSaved = btn.classList.contains("saved");
  try {
    if (isSaved) {
      await api.delete(`/api/posts/${postId}/bookmark`);
      btn.classList.remove("saved");
      btn.innerHTML = "🔖 Save";
      showToast("Post removed from saved bookmarks.");
    } else {
      await api.post(`/api/posts/${postId}/bookmark`, {});
      btn.classList.add("saved");
      btn.innerHTML = "🔖 Saved";
      showToast("Post saved to bookmarks!");
    }
  } catch (err) {
    showToast(err.message || "Action failed.");
  }
};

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
