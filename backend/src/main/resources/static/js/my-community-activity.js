if (!auth.requireAuthentication()) {
  // redirected
} else {
  initMyActivity();
}

async function initMyActivity() {
  document.getElementById("logout-btn")?.addEventListener("click", () => auth.logout());
  await loadActivity();
}

async function loadActivity() {
  try {
    const res = await api.get("/api/community/my-activity");
    const data = res.data;

    document.getElementById("stat-posts").textContent = data.myPostsCount || 0;
    document.getElementById("stat-answers").textContent = data.myAnswersCount || 0;
    document.getElementById("stat-comments").textContent = data.myCommentsCount || 0;
    document.getElementById("stat-saved").textContent = data.savedPostsCount || 0;

    renderList(data.recentPosts, document.getElementById("my-posts-list"), "You haven't published any posts yet.");
    renderAnswersList(data.recentAnswers, document.getElementById("my-answers-list"));
    renderList(data.recentSavedPosts, document.getElementById("my-saved-list"), "No saved posts.");
  } catch (err) {
    document.getElementById("my-posts-list").innerHTML = `<div class="state-box"><p>${escapeHtml(err.message || "Failed to load activity")}</p></div>`;
  }
}

function renderList(posts, container, emptyMsg) {
  if (!posts || posts.length === 0) {
    container.innerHTML = `<p class="muted" style="font-size: 0.88rem;">${emptyMsg}</p>`;
    return;
  }

  container.innerHTML = posts.map((p) => `
    <div class="post-card" style="margin: 0; padding: 14px 18px;">
      <div style="display: flex; justify-content: space-between; align-items: center;">
        <span class="post-type-badge">${escapeHtml(p.postType)}</span>
        <span class="muted" style="font-size: 0.78rem;">${formatDate(p.createdAt)}</span>
      </div>
      <a href="/post.html?id=${p.id}" class="post-title" style="font-size: 1.05rem; margin-top: 6px;">${escapeHtml(p.title || p.content.substring(0, 70))}</a>
      <div style="display: flex; gap: 12px; font-size: 0.8rem; color: #94a3b8; margin-top: 8px;">
        <span>♥ ${p.likeCount} likes</span>
        <span>💬 ${p.commentCount} comments</span>
      </div>
    </div>
  `).join("");
}

function renderAnswersList(answers, container) {
  if (!answers || answers.length === 0) {
    container.innerHTML = '<p class="muted" style="font-size: 0.88rem;">You haven\'t answered any questions yet.</p>';
    return;
  }

  container.innerHTML = answers.map((a) => `
    <div class="answer-card ${a.isAccepted ? 'accepted' : ''}" style="margin: 0;">
      <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 6px;">
        <a href="/post.html?id=${a.postId}" style="font-weight: 600; color: #60a5fa; text-decoration: none; font-size: 0.9rem;">View Question Thread &rarr;</a>
        ${a.isAccepted ? '<span class="accepted-badge">✓ Accepted Solution</span>' : ''}
      </div>
      <div style="font-size: 0.9rem; color: #cbd5e1;">${escapeHtml(a.content)}</div>
    </div>
  `).join("");
}

function formatDate(iso) {
  if (!iso) return "—";
  try {
    return new Date(iso).toLocaleDateString(undefined, { month: "short", day: "numeric" });
  } catch {
    return String(iso);
  }
}

function escapeHtml(s) {
  return String(s ?? "").replace(/[&<>"']/g, (c) => ({
    "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;",
  }[c]));
}
