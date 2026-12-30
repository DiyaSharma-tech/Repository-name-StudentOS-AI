if (!auth.requireAuthentication()) {
  // redirected to login
} else {
  initTopic();
}

function parseTopicId() {
  const raw = new URLSearchParams(window.location.search).get("id");
  const id = Number(raw);
  if (!raw || !Number.isInteger(id) || id <= 0) {
    return null;
  }
  return id;
}

let currentTopic = null;
let completing = false;

function showLoading() {
  document.getElementById("state-loading").classList.remove("hidden");
  document.getElementById("state-error").classList.add("hidden");
  document.getElementById("topic").classList.add("hidden");
}

function showError(title, message) {
  document.getElementById("state-loading").classList.add("hidden");
  document.getElementById("state-error").classList.remove("hidden");
  document.getElementById("topic").classList.add("hidden");
  document.getElementById("error-title").textContent = title;
  document.getElementById("error-message").textContent = message;
}

function showTopic() {
  document.getElementById("state-loading").classList.add("hidden");
  document.getElementById("state-error").classList.add("hidden");
  document.getElementById("topic").classList.remove("hidden");
}

function escapeHtml(text) {
  return String(text ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}

/**
 * Render topic HTML through a strict element/attribute allowlist.
 * Topic content may be authored or imported, so never trust it as raw HTML.
 */
function sanitizeTopicContent(html) {
  const allowedTags = new Set([
    "P", "BR", "STRONG", "B", "EM", "I", "U", "UL", "OL", "LI",
    "H1", "H2", "H3", "H4", "BLOCKQUOTE", "PRE", "CODE", "A", "HR"
  ]);
  const parsed = new DOMParser().parseFromString(String(html), "text/html");

  function cleanNode(node) {
    if (node.nodeType === Node.TEXT_NODE) {
      return document.createTextNode(node.textContent || "");
    }
    if (node.nodeType !== Node.ELEMENT_NODE || !allowedTags.has(node.tagName)) {
      const fragment = document.createDocumentFragment();
      node.childNodes.forEach((child) => fragment.append(cleanNode(child)));
      return fragment;
    }

    const clean = document.createElement(node.tagName.toLowerCase());
    if (node.tagName === "A") {
      const href = node.getAttribute("href");
      if (href) {
        try {
          const url = new URL(href, window.location.origin);
          if (url.protocol === "https:" || url.protocol === "http:") {
            clean.setAttribute("href", url.href);
            clean.setAttribute("target", "_blank");
            clean.setAttribute("rel", "noopener noreferrer");
          }
        } catch {
          // Invalid links are rendered as plain text.
        }
      }
    }
    node.childNodes.forEach((child) => clean.append(cleanNode(child)));
    return clean;
  }

  const fragment = document.createDocumentFragment();
  parsed.body.childNodes.forEach((node) => fragment.append(cleanNode(node)));
  return fragment;
}

function difficultyClass(difficulty) {
  return String(difficulty || "").toLowerCase();
}

function resourceMeta(type) {
  const map = {
    VIDEO: ["🎬", "Video"],
    PDF: ["📄", "PDF"],
    ARTICLE: ["📰", "Article"],
    DOCUMENTATION: ["📚", "Documentation"],
    CODE: ["💻", "Code"],
    EXAMPLE: ["🧪", "Example"],
  };
  return map[type] || ["🔗", type || "Link"];
}

function isSafeUrl(url) {
  try {
    const u = new URL(url);
    return u.protocol === "https:" || u.protocol === "http:";
  } catch {
    return false;
  }
}

async function initTopic() {
  const id = parseTopicId();
  if (id == null) {
    showError("Invalid topic.", "The topic id in the URL is not valid.");
    return;
  }
  showLoading();
  try {
    const res = await api.get(`/api/classroom/topics/${id}`);
    currentTopic = res.data;
    renderTopic(currentTopic);
    showTopic();
  } catch (err) {
    showError("Topic not found.", err.message || "Please try again.");
  }
}

function renderTopic(t) {
  document.getElementById("topic-subject").textContent = `Subject: ${t.subjectName}`;
  document.getElementById("topic-title").textContent = t.title;
  document.getElementById("back-link").href = `/subject.html?id=${t.subjectId}`;

  const chips = [`<span class="chip ${difficultyClass(t.difficulty)}">${escapeHtml(t.difficulty)}</span>`];
  chips.push(`<span class="chip">⏱ ${t.estimatedMinutes} min</span>`);
  document.getElementById("meta-chips").innerHTML = chips.join("");

  document.getElementById("topic-pct").textContent = `${t.progressPercentage}%`;
  document.getElementById("topic-bar").style.width = `${t.progressPercentage}%`;
  const contentEl = document.getElementById("topic-content");
  contentEl.replaceChildren(sanitizeTopicContent(t.content || ""));

  const btn = document.getElementById("complete-btn");
  if (t.completed) {
    btn.disabled = true;
    btn.textContent = "✓ Completed";
  } else {
    btn.disabled = false;
    btn.textContent = "Mark as Completed";
  }

  renderResources(t.resources || []);
  if (t.completed) loadNextStep();
}

async function loadNextStep() {
  const card = document.getElementById("next-step-card");
  const link = document.getElementById("next-step-link");
  const detail = document.getElementById("next-step-detail");
  card.classList.add("hidden");
  try {
    const response = await api.get("/api/classroom/recommendation");
    const recommendation = response.data;
    const nextId = Number(recommendation?.topicId);
    if (!Number.isSafeInteger(nextId) || nextId <= 0 || nextId === Number(currentTopic?.id)) {
      detail.textContent = recommendation?.reason || "You are all caught up in your classroom.";
      card.classList.remove("hidden");
      link.classList.add("hidden");
      return;
    }
    link.href = `/topic.html?id=${nextId}`;
    link.textContent = `Continue: ${recommendation.topicTitle || "Next topic"}`;
    detail.textContent = recommendation.reason || "Your next recommended learning step is ready.";
    link.classList.remove("hidden");
    card.classList.remove("hidden");
  } catch {
    // Completion remains successful even if the recommendation service is unavailable.
  }
}

function renderResources(resources) {
  const el = document.getElementById("resources-content");
  if (!resources || resources.length === 0) {
    el.innerHTML = `<p class="empty-note">No learning resources are available for this topic yet.</p>`;
    return;
  }
  el.innerHTML = `
    <div class="resource-list">
      ${resources.map((r) => {
        const [icon, label] = resourceMeta(r.type);
        if (!isSafeUrl(r.url)) {
          return `<div class="resource-item"><span class="resource-icon">${icon}</span>
            <div><div class="resource-title">${escapeHtml(r.title)}</div>
            <div class="resource-desc">Unavailable (unsafe URL)</div></div></div>`;
        }
        return `<a class="resource-item" href="${escapeHtml(r.url)}" target="_blank" rel="noopener noreferrer">
          <span class="resource-icon">${icon}</span>
          <div>
            <div class="resource-title">${escapeHtml(r.title)}</div>
            <div class="resource-type">${label}</div>
            ${r.description ? `<div class="resource-desc">${escapeHtml(r.description)}</div>` : ""}
          </div>
        </a>`;
      }).join("")}
    </div>`;
}

async function completeTopic() {
  if (completing || !currentTopic || currentTopic.completed) return;
  completing = true;
  const btn = document.getElementById("complete-btn");
  btn.classList.add("loading");
  const toast = document.getElementById("xp-toast");
  toast.classList.add("hidden");
  try {
    const res = await api.post(`/api/classroom/topics/${currentTopic.id}/complete`, {});
    const result = res.data;
    currentTopic.completed = true;
    currentTopic.progressPercentage = 100;
    btn.disabled = true;
    btn.textContent = "✓ Completed";
    document.getElementById("topic-pct").textContent = "100%";
    document.getElementById("topic-bar").style.width = "100%";
    if (result.xpEarned > 0) {
      toast.textContent = `+${result.xpEarned} XP earned!`;
    } else {
      toast.textContent = "Already completed — no extra XP.";
    }
    toast.classList.remove("hidden");
    await loadNextStep();
  } catch (err) {
    toast.textContent = err.message || "Could not complete the topic.";
    toast.classList.remove("hidden");
  } finally {
    completing = false;
    btn.classList.remove("loading");
  }
}

document.getElementById("complete-btn").addEventListener("click", completeTopic);
document.getElementById("retry-btn").addEventListener("click", initTopic);
document.getElementById("logout-btn").addEventListener("click", () => auth.logout());
