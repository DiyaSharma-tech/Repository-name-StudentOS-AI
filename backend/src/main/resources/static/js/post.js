if (!auth.requireAuthentication()) {
  // redirected
} else {
  initPostPage();
}

const params = new URLSearchParams(window.location.search);
const postId = params.get("id");
let currentPostDetail = null;

async function initPostPage() {
  document.getElementById("logout-btn")?.addEventListener("click", () => auth.logout());

  if (!postId) {
    document.getElementById("post-root").innerHTML = '<div class="state-box"><p>Missing post ID.</p></div>';
    return;
  }

  document.getElementById("submit-comment-btn")?.addEventListener("click", submitComment);
  document.getElementById("submit-answer-btn")?.addEventListener("click", submitAnswer);

  setupReportDialog();
  await loadPostDetails();
}

async function loadPostDetails() {
  const root = document.getElementById("post-root");
  try {
    const res = await api.get(`/api/posts/${postId}`);
    currentPostDetail = res.data;
    const p = currentPostDetail.post;

    const likeClass = p.isLiked ? "active" : "";
    const saveClass = p.isSaved ? "saved" : "";
    const isQuestion = p.postType === "QUESTION";

    root.innerHTML = `
      <div class="post-card">
        <div class="post-header">
          <div class="post-author-meta">
            <div class="author-avatar">${escapeHtml(p.authorName ? p.authorName.charAt(0).toUpperCase() : "S")}</div>
            <div class="author-info">
              <a class="author-name" href="/public-profile.html?id=${p.userId}">${escapeHtml(p.authorName || "Student")}</a>
              <span class="author-headline">${escapeHtml(p.authorHeadline || "")} · ${formatDate(p.createdAt)}</span>
            </div>
          </div>
          <div style="display: flex; gap: 8px; align-items: center;">
            <span class="post-type-badge">${escapeHtml(p.postType)}</span>
            <button class="action-btn" onclick="openReportModal('POST', ${p.id})">⋮ Report</button>
          </div>
        </div>

        ${p.title ? `<h1 class="post-title" style="font-size: 1.4rem;">${escapeHtml(p.title)}</h1>` : ""}
        <div class="post-content" style="font-size: 1.05rem;">${escapeHtml(p.content)}</div>

        <div class="post-footer">
          <button class="action-btn ${likeClass}" onclick="toggleLikePost(${p.id}, this)">
            ♥ <span>${p.likeCount || 0}</span>
          </button>
          <button class="action-btn ${saveClass}" onclick="toggleSavePost(${p.id}, this)">
            🔖 <span>${p.isSaved ? 'Saved' : 'Save'}</span>
          </button>
          <button class="action-btn" onclick="fetchAiSummary(${p.id})">⚡ AI Summary</button>
        </div>
      </div>

      <div id="ai-summary-box" class="state-box hidden" style="background: rgba(59,130,246,0.08); border: 1px solid rgba(59,130,246,0.3); text-align: left; margin-bottom: 20px;">
        <h4 style="margin: 0 0 6px 0; color: #93c5fd;">⚡ AI Discussion Summary</h4>
        <p id="ai-summary-text" style="color: #cbd5e1; font-size: 0.95rem; margin: 0;"></p>
      </div>
    `;

    // Answers section for QUESTION
    if (isQuestion) {
      document.getElementById("answers-section").style.display = "block";
      renderAnswers(currentPostDetail.answers || []);
    } else {
      document.getElementById("answers-section").style.display = "none";
    }

    renderComments(currentPostDetail.comments || []);
  } catch (err) {
    root.innerHTML = `<div class="state-box"><p>${escapeHtml(err.message || "Failed to load post")}</p></div>`;
  }
}

function renderAnswers(answersList) {
  const container = document.getElementById("answers-list");
  if (answersList.length === 0) {
    container.innerHTML = '<p class="muted" style="font-size: 0.88rem;">No answers yet. Be the first to provide a solution!</p>';
    return;
  }

  const isPostAuthor = currentPostDetail.post.isAuthor;

  container.innerHTML = answersList.map((a) => `
    <div class="answer-card ${a.isAccepted ? 'accepted' : ''}">
      <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px;">
        <div style="display: flex; align-items: center; gap: 8px;">
          <strong>${escapeHtml(a.authorName || "Student")}</strong>
          <span class="muted" style="font-size: 0.78rem;">${formatDate(a.createdAt)}</span>
        </div>
        <div>
          ${a.isAccepted ? '<span class="accepted-badge">✓ Accepted Solution</span>' : (isPostAuthor ? `<button class="nav-btn" style="font-size: 0.75rem; padding: 2px 8px;" onclick="acceptAnswer(${a.id})">Mark Accepted</button>` : '')}
        </div>
      </div>
      <div style="color: #e2e8f0; line-height: 1.6; font-size: 0.95rem;">${escapeHtml(a.content)}</div>
    </div>
  `).join("");
}

function renderComments(commentsList) {
  const container = document.getElementById("comments-list");
  if (commentsList.length === 0) {
    container.innerHTML = '<p class="muted" style="font-size: 0.88rem;">No comments yet.</p>';
    return;
  }

  container.innerHTML = commentsList.map((c) => `
    <div class="comment-card">
      <div style="display: flex; justify-content: space-between; align-items: center;">
        <span style="font-weight: 600; font-size: 0.9rem;">${escapeHtml(c.authorName || "Student")}</span>
        <span class="muted" style="font-size: 0.78rem;">${formatDate(c.createdAt)}</span>
      </div>
      <p style="margin: 4px 0; color: #cbd5e1; font-size: 0.92rem;">${escapeHtml(c.content)}</p>

      ${c.replies && c.replies.length ? `
        <div class="replies-wrap">
          ${c.replies.map((r) => `
            <div class="reply-item">
              <span style="font-weight: 600; font-size: 0.85rem;">${escapeHtml(r.authorName || "Student")}</span>
              <p style="margin: 2px 0; color: #94a3b8; font-size: 0.88rem;">${escapeHtml(r.content)}</p>
            </div>
          `).join("")}
        </div>
      ` : ""}
    </div>
  `).join("");
}

async function submitComment() {
  const input = document.getElementById("new-comment-content");
  const content = input.value.trim();
  if (!content) return;

  try {
    await api.post(`/api/posts/${postId}/comments`, { content: content });
    input.value = "";
    showToast("Comment posted.");
    await loadPostDetails();
  } catch (err) {
    showToast(err.message || "Failed to post comment.");
  }
}

async function submitAnswer() {
  const input = document.getElementById("new-answer-content");
  const content = input.value.trim();
  if (!content) return;

  try {
    await api.post(`/api/questions/${postId}/answers`, { content: content });
    input.value = "";
    showToast("Answer posted!");
    await loadPostDetails();
  } catch (err) {
    showToast(err.message || "Failed to post answer.");
  }
}

window.acceptAnswer = async function(answerId) {
  try {
    await api.post(`/api/answers/${answerId}/accept`, {});
    showToast("Answer marked as accepted solution!");
    await loadPostDetails();
  } catch (err) {
    showToast(err.message || "Failed to accept answer.");
  }
};

window.fetchAiSummary = async function(id) {
  const box = document.getElementById("ai-summary-box");
  const text = document.getElementById("ai-summary-text");
  box.classList.remove("hidden");
  text.textContent = "AI Agent is generating discussion summary...";

  try {
    const res = await api.post(`/api/posts/${id}/ai-summary`, {});
    text.textContent = res.data.summary || "Summary generated.";
  } catch (err) {
    text.textContent = "Summary unavailable.";
  }
};

window.toggleLikePost = async function(id, btn) {
  const isLiked = btn.classList.contains("active");
  const span = btn.querySelector("span");
  let c = parseInt(span.textContent, 10) || 0;
  try {
    if (isLiked) {
      await api.delete(`/api/posts/${id}/like`);
      btn.classList.remove("active");
      span.textContent = Math.max(0, c - 1);
    } else {
      await api.post(`/api/posts/${id}/like`, {});
      btn.classList.add("active");
      span.textContent = c + 1;
    }
  } catch {}
};

window.toggleSavePost = async function(id, btn) {
  const isSaved = btn.classList.contains("saved");
  const span = btn.querySelector("span");
  try {
    if (isSaved) {
      await api.delete(`/api/posts/${id}/bookmark`);
      btn.classList.remove("saved");
      span.textContent = "Save";
      showToast("Removed from saved.");
    } else {
      await api.post(`/api/posts/${id}/bookmark`, {});
      btn.classList.add("saved");
      span.textContent = "Saved";
      showToast("Saved to bookmarks!");
    }
  } catch {}
};

// Report dialog
let reportingTargetType = null;
let reportingTargetId = null;

function setupReportDialog() {
  const dialog = document.getElementById("report-dialog");
  document.getElementById("close-report-btn")?.addEventListener("click", () => dialog.close());
  document.getElementById("cancel-report-btn")?.addEventListener("click", () => dialog.close());

  document.getElementById("report-form")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const f = new FormData(e.target);
    try {
      await api.post("/api/reports", {
        targetType: reportingTargetType,
        targetId: reportingTargetId,
        reason: f.get("reason")
      });
      dialog.close();
      showToast("Report submitted to moderation queue.");
    } catch (err) {
      showToast(err.message || "Failed to submit report.");
    }
  });
}

window.openReportModal = function(type, id) {
  reportingTargetType = type;
  reportingTargetId = id;
  document.getElementById("report-dialog").showModal();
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
