async function loadRecommendations() {
  try {
    const res = await api.get("/api/recommendations");
    const data = res.data;
    if (!data) return;

    const ctx = data.studentContext || {};
    document.getElementById("hero-context-text").textContent =
      `Tailored for ${ctx.name || "Student"} • Career Goal: ${ctx.careerGoal || "Software Engineering"} • Target Role: ${ctx.targetRole || "Backend Developer"}`;

    // 1. Daily Priorities
    const daily = data.dailyPlan || {};
    document.getElementById("daily-summary").textContent = daily.summary || "Complete your daily targets to stay on track.";
    const dailyContainer = document.getElementById("daily-priorities-list");
    if (daily.priorities && daily.priorities.length > 0) {
      dailyContainer.innerHTML = daily.priorities.map(p => `
        <div style="display:flex; justify-content:space-between; align-items:center; padding:12px 16px; background:#1e293b; border-radius:8px; border:1px solid #334155;">
          <div>
            <div style="display:flex; align-items:center; gap:8px;">
              <span class="rec-badge badge-${p.priority ? p.priority.toLowerCase() : 'medium'}">${p.priority || 'MEDIUM'}</span>
              <strong style="color:#f8fafc;">${escapeHtml(p.title)}</strong>
            </div>
            <p style="color:#94a3b8; font-size:0.85rem; margin:4px 0 0;">${escapeHtml(p.reason || p.subtitle || "")}</p>
          </div>
          <a href="${p.actionUrl || '#'}" class="btn-action" style="flex:0 0 auto;">${p.actionLabel || 'Start'}</a>
        </div>
      `).join("");
    } else {
      dailyContainer.innerHTML = `<p style="color:#94a3b8; font-size:0.9rem;">You're all caught up for today!</p>`;
    }

    // 2. Skill Gaps
    const skillsGrid = document.getElementById("skills-grid");
    const skillList = data.skills || [];
    if (skillList.length > 0) {
      skillsGrid.innerHTML = skillList.map(s => `
        <div class="rec-card">
          <div>
            <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:8px;">
              <span class="rec-badge badge-${s.priority ? s.priority.toLowerCase() : 'medium'}">${s.priority} PRIORITY</span>
              <span class="rec-badge badge-match">${s.score}% Match Value</span>
            </div>
            <h3 style="color:#f8fafc; font-size:1.1rem; margin-bottom:6px;">${escapeHtml(s.title)}</h3>
            <p style="color:#94a3b8; font-size:0.85rem; margin-bottom:12px;">${escapeHtml(s.subtitle || "")}</p>
            <p style="color:#cbd5e1; font-size:0.85rem; line-height:1.4;">${escapeHtml(s.reason || "")}</p>
          </div>
          <div class="rec-actions">
            <a href="${s.actionUrl || '/coding.html'}" class="btn-action">${s.actionLabel || 'Practice'}</a>
            <button type="button" class="btn-icon" onclick="giveFeedback(${s.id}, 'HELPFUL')">👍</button>
            <button type="button" class="btn-icon" onclick="dismissRec(${s.id})">✕</button>
          </div>
        </div>
      `).join("");
    } else {
      skillsGrid.innerHTML = `<p style="color:#94a3b8;">Great job! No critical skill gaps detected for your current level.</p>`;
    }

    // 3. Opportunities
    const oppsGrid = document.getElementById("opportunities-grid");
    const oppList = data.opportunities || [];
    if (oppList.length > 0) {
      oppsGrid.innerHTML = oppList.map(o => `
        <div class="rec-card">
          <div>
            <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:8px;">
              <span class="rec-badge badge-match">${o.score}% Match</span>
              <span style="color:#64748b; font-size:0.8rem;">${o.metadata && o.metadata.deadline ? 'Deadline: ' + o.metadata.deadline.substring(0,10) : ''}</span>
            </div>
            <h3 style="color:#f8fafc; font-size:1.1rem; margin-bottom:6px;">${escapeHtml(o.title)}</h3>
            <p style="color:#94a3b8; font-size:0.85rem; margin-bottom:12px;">${escapeHtml(o.subtitle || "")}</p>
            <p style="color:#cbd5e1; font-size:0.85rem; line-height:1.4;">${escapeHtml(o.reason || "")}</p>
          </div>
          <div class="rec-actions">
            <a href="${o.actionUrl || '/opportunities.html'}" class="btn-action">${o.actionLabel || 'View Opportunity'}</a>
            <button type="button" class="btn-icon" onclick="giveFeedback(${o.id}, 'HELPFUL')">👍</button>
            <button type="button" class="btn-icon" onclick="dismissRec(${o.id})">✕</button>
          </div>
        </div>
      `).join("");
    } else {
      oppsGrid.innerHTML = `<p style="color:#94a3b8;">No new opportunities found matching your criteria. Check back soon!</p>`;
    }

    // 4. News
    const newsGrid = document.getElementById("news-grid");
    const newsList = data.news || [];
    if (newsList.length > 0) {
      newsGrid.innerHTML = newsList.map(n => `
        <div class="rec-card">
          <div>
            <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:8px;">
              <span class="rec-badge badge-medium">${n.metadata && n.metadata.category ? n.metadata.category : 'Tech'}</span>
              <span class="rec-badge badge-match">${n.score}% Relevant</span>
            </div>
            <h3 style="color:#f8fafc; font-size:1.05rem; margin-bottom:6px;">${escapeHtml(n.title)}</h3>
            <p style="color:#94a3b8; font-size:0.85rem; margin-bottom:12px;">${escapeHtml(n.subtitle || "")}</p>
            <p style="color:#cbd5e1; font-size:0.85rem; line-height:1.4;">${escapeHtml(n.reason || "")}</p>
          </div>
          <div class="rec-actions">
            <a href="${n.actionUrl || '/news.html'}" class="btn-action">${n.actionLabel || 'Read Article'}</a>
            <button type="button" class="btn-icon" onclick="giveFeedback(${n.id}, 'HELPFUL')">👍</button>
          </div>
        </div>
      `).join("");
    } else {
      newsGrid.innerHTML = `<p style="color:#94a3b8;">No personalized news available at this moment.</p>`;
    }

    // 5. Communities
    const commsGrid = document.getElementById("communities-grid");
    const commsList = data.communities || [];
    if (commsList.length > 0) {
      commsGrid.innerHTML = commsList.map(c => `
        <div class="rec-card">
          <div>
            <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:8px;">
              <span class="rec-badge badge-high">${c.metadata && c.metadata.category ? c.metadata.category : 'Community'}</span>
              <span class="rec-badge badge-match">${c.score}% Match</span>
            </div>
            <h3 style="color:#f8fafc; font-size:1.1rem; margin-bottom:6px;">${escapeHtml(c.title)}</h3>
            <p style="color:#94a3b8; font-size:0.85rem; margin-bottom:12px;">${escapeHtml(c.subtitle || "")}</p>
            <p style="color:#cbd5e1; font-size:0.85rem; line-height:1.4;">${escapeHtml(c.reason || "")}</p>
          </div>
          <div class="rec-actions">
            <a href="${c.actionUrl || '/community.html'}" class="btn-action">${c.actionLabel || 'Explore & Join'}</a>
            <button type="button" class="btn-icon" onclick="giveFeedback(${c.id}, 'HELPFUL')">👍</button>
          </div>
        </div>
      `).join("");
    } else {
      commsGrid.innerHTML = `<p style="color:#94a3b8;">No suggested communities at this time.</p>`;
    }
  } catch (err) {
    console.error("Failed to load recommendations:", err);
  }
}

async function giveFeedback(id, feedbackType) {
  try {
    await api.post(`/api/recommendations/${id}/feedback`, { feedback: feedbackType });
    alert("Thank you for your feedback!");
  } catch (e) {
    console.warn("Feedback error:", e);
  }
}

async function dismissRec(id) {
  try {
    await api.post(`/api/recommendations/${id}/dismiss`);
    await loadRecommendations();
  } catch (e) {
    console.warn("Dismiss error:", e);
  }
}

function escapeHtml(text) {
  if (!text) return "";
  return text.replace(/[&<>"']/g, function(m) {
    return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#039;' }[m];
  });
}

(async function init() {
  if (!auth.requireAuthentication()) return;
  await loadRecommendations();
})();
