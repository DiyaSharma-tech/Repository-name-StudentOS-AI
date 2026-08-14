if (!auth.requireAuthentication()) {
  // redirected
} else {
  initCommunityDetails();
}

const params = new URLSearchParams(window.location.search);
const communityId = params.get("id");
let currentCommunity = null;

async function initCommunityDetails() {
  document.getElementById("logout-btn")?.addEventListener("click", () => auth.logout());

  if (!communityId) {
    document.getElementById("community-header-root").innerHTML = '<div class="state-box"><p>Missing community ID.</p></div>';
    return;
  }

  document.getElementById("submit-community-post-btn")?.addEventListener("click", publishCommunityPost);

  await loadCommunityData();
  await loadCommunityPosts();
}

async function loadCommunityData() {
  const root = document.getElementById("community-header-root");
  try {
    const res = await api.get(`/api/communities/${communityId}`);
    currentCommunity = res.data;

    const isMember = currentCommunity.isMember;
    const joinLabel = isMember ? "Joined ✓ (Leave)" : "Join Community";
    const joinClass = isMember ? "nav-btn" : "nav-btn primary-btn";

    root.innerHTML = `
      <div class="post-card" style="padding: 24px;">
        <div style="display: flex; justify-content: space-between; align-items: flex-start; flex-wrap: wrap; gap: 12px;">
          <div>
            <span class="category-badge">${escapeHtml(currentCommunity.category)}</span>
            <h1 style="margin: 8px 0 4px 0; font-size: 1.6rem;">${escapeHtml(currentCommunity.name)}</h1>
            <p class="muted" style="margin: 0; font-size: 0.95rem; line-height: 1.5;">${escapeHtml(currentCommunity.description || "")}</p>
          </div>
          <button id="join-leave-btn" class="${joinClass}" onclick="toggleMembership()">${joinLabel}</button>
        </div>

        <div style="display: flex; gap: 20px; margin-top: 16px; font-size: 0.88rem; color: #94a3b8; flex-wrap: wrap;">
          <span>👥 <strong>${currentCommunity.memberCount}</strong> Members</span>
          <span>📝 <strong>${currentCommunity.postCount}</strong> Posts</span>
          <span>🔒 Visibility: <strong>${escapeHtml(currentCommunity.visibility)}</strong></span>
        </div>

        ${currentCommunity.rules ? `
          <div style="background: rgba(15,23,42,0.6); padding: 12px 16px; border-radius: 8px; margin-top: 14px; font-size: 0.85rem; color: #cbd5e1;">
            📜 <strong>Community Rules:</strong> ${escapeHtml(currentCommunity.rules)}
          </div>
        ` : ""}
      </div>
    `;
  } catch (err) {
    root.innerHTML = `<div class="state-box"><p>${escapeHtml(err.message || "Failed to load community")}</p></div>`;
  }
}

async function loadCommunityPosts() {
  const container = document.getElementById("community-posts-list");
  try {
    const res = await api.get(`/api/communities/${communityId}/posts?page=0&size=20`);
    const list = res.data.content || [];

    if (list.length === 0) {
      container.innerHTML = '<div class="state-box"><p>No posts in this community yet. Be the first to start a conversation!</p></div>';
      return;
    }

    container.innerHTML = list.map((p) => `
      <div class="post-card">
        <div class="post-header">
          <div class="post-author-meta">
            <div class="author-avatar">${escapeHtml(p.authorName ? p.authorName.charAt(0).toUpperCase() : "S")}</div>
            <div class="author-info">
              <a class="author-name" href="/public-profile.html?id=${p.userId}">${escapeHtml(p.authorName || "Student")}</a>
              <span class="author-headline">${formatDate(p.createdAt)}</span>
            </div>
          </div>
          <span class="post-type-badge">${escapeHtml(p.postType)}</span>
        </div>

        ${p.title ? `<a class="post-title" href="/post.html?id=${p.id}">${escapeHtml(p.title)}</a>` : ""}
        <div class="post-content">${escapeHtml(p.content)}</div>

        <div class="post-footer">
          <a class="nav-btn" href="/post.html?id=${p.id}">View Thread &rarr;</a>
          <span class="muted" style="margin-left: auto; font-size: 0.85rem;">♥ ${p.likesCount || 0} · 💬 ${p.commentsCount || 0} comments</span>
        </div>
      </div>
    `).join("");
  } catch (err) {
    container.innerHTML = `<div class="state-box"><p>${escapeHtml(err.message || "Failed to load posts")}</p></div>`;
  }
}

async function publishCommunityPost() {
  const titleInput = document.getElementById("community-post-title");
  const contentInput = document.getElementById("community-post-content");
  const typeSelect = document.getElementById("community-post-type");
  const btn = document.getElementById("submit-community-post-btn");

  const title = titleInput.value.trim();
  const content = contentInput.value.trim();
  const postType = typeSelect.value;

  if (!content) {
    showToast("Please write some content.");
    return;
  }

  btn.disabled = true;
  try {
    await api.post(`/api/communities/${communityId}/posts`, {
      title: title || null,
      content: content,
      postType: postType,
      communityId: parseInt(communityId, 10)
    });
    titleInput.value = "";
    contentInput.value = "";
    showToast("Post published in community!");
    await Promise.all([loadCommunityData(), loadCommunityPosts()]);
  } catch (err) {
    showToast(err.message || "Failed to publish post.");
  } finally {
    btn.disabled = false;
  }
}

window.toggleMembership = async function() {
  if (!currentCommunity) return;
  const isMember = currentCommunity.isMember;
  try {
    if (isMember) {
      await api.post(`/api/communities/${communityId}/leave`, {});
      showToast("Left community.");
    } else {
      await api.post(`/api/communities/${communityId}/join`, {});
      showToast("Joined community!");
    }
    await loadCommunityData();
  } catch (err) {
    showToast(err.message || "Action failed.");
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
