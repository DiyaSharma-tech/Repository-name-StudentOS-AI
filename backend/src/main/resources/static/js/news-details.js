if (!auth.requireAuthentication()) {
  // redirected
} else {
  initArticleDetail();
}

const params = new URLSearchParams(window.location.search);
const articleId = params.get("id");
let currentArticle = null;

async function initArticleDetail() {
  document.getElementById("logout-btn")?.addEventListener("click", () => auth.logout());

  if (!articleId) {
    document.getElementById("detail-root").innerHTML = `
      <div class="state-box"><p>Missing article ID.</p><a class="nav-btn" href="/news.html">Return to News</a></div>
    `;
    return;
  }

  await loadArticle();
}

async function loadArticle() {
  const root = document.getElementById("detail-root");
  try {
    const res = await api.get(`/api/news/${articleId}`);
    currentArticle = res.data;

    // Mark as read in background
    api.post(`/api/news/${articleId}/read`, {}).catch(() => {});

    renderArticle(currentArticle);
  } catch (err) {
    root.innerHTML = `
      <div class="state-box"><p>${escapeHtml(err.message || "Failed to load article")}</p><a class="nav-btn" href="/news.html">Return to News</a></div>
    `;
  }
}

function renderArticle(a) {
  const root = document.getElementById("detail-root");
  const catLabel = (a.category || "TECHNOLOGY").replace("_", " ");
  const saveLabel = a.savedStatus ? "Saved ★" : "Save Article ☆";
  const savedClass = a.savedStatus ? "primary-btn" : "";

  root.innerHTML = `
    <a class="back-link" href="/news.html" style="color: #60a5fa; text-decoration: none; font-size: 0.9rem;">&larr; Back to News Feed</a>

    <header class="article-header">
      <div class="article-meta-row">
        <span class="category-badge">${escapeHtml(catLabel)}</span>
        <span>${escapeHtml(a.sourceName)}</span>
        <span>·</span>
        <span>${formatDate(a.publishedAt)}</span>
        ${a.author ? `<span>· By ${escapeHtml(a.author)}</span>` : ""}
        <span class="score-pill" style="margin-left: auto;">Career Fit ${a.relevanceScore}%</span>
      </div>

      <h1 class="article-title-lg">${escapeHtml(a.title)}</h1>

      ${a.careerReason ? `
        <div class="news-relevance-banner" style="font-size: 0.95rem; padding: 12px 16px;">
          💡 <strong>Why this matters for your career:</strong> ${escapeHtml(a.careerReason)}
        </div>
      ` : ""}

      ${a.imageUrl ? `<img class="article-banner-img" src="${escapeHtml(a.imageUrl)}" alt="${escapeHtml(a.title)}" />` : ""}

      <div style="display: flex; gap: 10px; margin-top: 8px; flex-wrap: wrap;">
        <button id="save-btn" class="nav-btn ${savedClass}" onclick="toggleSaveDetail()">${saveLabel}</button>
        <button class="nav-btn" onclick="shareArticle()">Share Link</button>
        <a class="nav-btn" href="/ai-mentor.html?prompt=${encodeURIComponent('Explain how this tech news applies to my career: ' + a.title)}">Discuss with AI Mentor</a>
      </div>
    </header>

    <!-- AI Summary Section -->
    <section class="ai-summary-card" id="ai-summary-box">
      <div style="display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 8px;">
        <h3 style="margin: 0; font-size: 1.15rem; color: #93c5fd;">⚡ AI Career Takeaway & Summary</h3>
        <button id="fetch-ai-summary-btn" class="nav-btn" style="font-size: 0.8rem;" onclick="loadAiSummary()">Generate In-Depth AI Analysis</button>
      </div>
      <div id="ai-summary-content">
        <p style="color: #cbd5e1; font-size: 0.95rem; margin: 0;">${escapeHtml(a.summary || a.description || "Click below to generate an AI career analysis.")}</p>
      </div>
    </section>

    <!-- Content / Excerpt -->
    <article class="article-content-card">
      <p style="font-size: 1.05rem; line-height: 1.7; margin-bottom: 20px;">
        ${escapeHtml(a.content || a.description || "")}
      </p>
      <div style="text-align: center; margin-top: 24px; padding-top: 16px; border-top: 1px solid rgba(255, 255, 255, 0.08);">
        <a class="nav-btn primary-btn" href="${escapeHtml(a.url)}" target="_blank" rel="noopener noreferrer" style="padding: 10px 20px; font-size: 0.95rem;">
          Read Full Original Story on ${escapeHtml(a.sourceName)} &rarr;
        </a>
      </div>
    </article>

    <!-- Related Skills -->
    ${a.relatedSkills && a.relatedSkills.length ? `
      <section class="article-header">
        <h3 style="margin: 0; font-size: 1.1rem;">🛠️ Related Skills & Technologies</h3>
        <div class="tech-tag-row">
          ${a.relatedSkills.map((s) => `<a class="tech-tag" href="/coding.html">${escapeHtml(s)} &rarr; Practice</a>`).join("")}
        </div>
      </section>
    ` : ""}

    <!-- Related Opportunities -->
    ${a.relatedOpportunities && a.relatedOpportunities.length ? `
      <section class="article-header">
        <h3 style="margin: 0; font-size: 1.1rem;">💼 Related Career Opportunities</h3>
        <div class="related-opps-grid">
          ${a.relatedOpportunities.map((o) => `
            <div class="related-opp-card">
              <a href="/opportunity-details.html?id=${o.id}" style="font-weight: 600; color: #f8fafc; text-decoration: none;">${escapeHtml(o.title)}</a>
              <span class="muted" style="font-size: 0.8rem;">${escapeHtml(o.companyName || "Organization")} · ${escapeHtml(o.location || "Remote")}</span>
              <span class="score-pill" style="align-self: flex-start; margin-top: 4px;">Match ${o.matchScore}%</span>
            </div>
          `).join("")}
        </div>
      </section>
    ` : ""}
  `;
}

window.loadAiSummary = async function() {
  const box = document.getElementById("ai-summary-content");
  const btn = document.getElementById("fetch-ai-summary-btn");
  if (btn) btn.disabled = true;
  box.innerHTML = '<div class="state-box"><div class="spinner"></div><p>AI Career Agent is analyzing the article...</p></div>';

  try {
    const res = await api.post(`/api/news/${articleId}/summary`, {});
    const s = res.data;
    box.innerHTML = `
      <div class="ai-summary-section">
        <h4>Key Takeaway</h4>
        <p>${escapeHtml(s.keyPoint)}</p>
      </div>
      <div class="ai-summary-section">
        <h4>Why It Matters</h4>
        <p>${escapeHtml(s.whyItMatters)}</p>
      </div>
      <div class="ai-summary-section">
        <h4>Career & Placement Relevance</h4>
        <p>${escapeHtml(s.careerImpact)}</p>
      </div>
      ${s.importantTechnologies && s.importantTechnologies.length ? `
        <div class="ai-summary-section">
          <h4>Technologies to Watch</h4>
          <div class="tech-tag-row">
            ${s.importantTechnologies.map((t) => `<span class="tech-tag">${escapeHtml(t)}</span>`).join("")}
          </div>
        </div>
      ` : ""}
      <div class="ai-summary-section">
        <h4>Industry Trajectory</h4>
        <p>${escapeHtml(s.potentialImpact)}</p>
      </div>
    `;
  } catch (err) {
    box.innerHTML = `<p style="color: #fca5a5;">${escapeHtml(err.message || "AI summary unavailable.")}</p>`;
    if (btn) btn.disabled = false;
  }
};

window.toggleSaveDetail = async function() {
  if (!currentArticle) return;
  const btn = document.getElementById("save-btn");
  const isSaved = currentArticle.savedStatus;
  try {
    if (isSaved) {
      await api.delete(`/api/news/${articleId}/save`);
      currentArticle.savedStatus = false;
      btn.classList.remove("primary-btn");
      btn.textContent = "Save Article ☆";
      showToast("Removed from saved articles");
    } else {
      await api.post(`/api/news/${articleId}/save`, {});
      currentArticle.savedStatus = true;
      btn.classList.add("primary-btn");
      btn.textContent = "Saved ★";
      showToast("Article saved to your bookmarks");
    }
  } catch (err) {
    showToast(err.message || "Save action failed");
  }
};

window.shareArticle = function() {
  const url = window.location.href;
  if (navigator.clipboard) {
    navigator.clipboard.writeText(url).then(() => showToast("Article link copied to clipboard!"));
  } else {
    prompt("Copy link:", url);
  }
};

function formatDate(iso) {
  if (!iso) return "—";
  try {
    return new Date(iso).toLocaleDateString(undefined, {
      year: "numeric", month: "short", day: "numeric"
    });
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
