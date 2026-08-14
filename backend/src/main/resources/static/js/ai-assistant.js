if (!auth.requireAuthentication()) {
  // redirected
} else {
  initAIAssistant();
}

let currentConversationId = null;
let pendingConsequentialAction = null;

function initAIAssistant() {
  document.getElementById("logout-btn")?.addEventListener("click", () => auth.logout());

  document.getElementById("send-btn")?.addEventListener("click", handleSendMessage);
  document.getElementById("chat-input")?.addEventListener("keydown", (e) => {
    if (e.key === "Enter" && !e.shiftKey) {
      e.preventDefault();
      handleSendMessage();
    }
  });

  document.getElementById("new-chat-btn")?.addEventListener("click", startNewChat);
  document.getElementById("archive-chat-btn")?.addEventListener("click", archiveCurrentChat);
  document.getElementById("delete-chat-btn")?.addEventListener("click", deleteCurrentChat);

  // Quick Action pills
  document.querySelectorAll(".quick-action-pill").forEach((btn) => {
    btn.addEventListener("click", () => {
      const prompt = btn.dataset.prompt;
      if (prompt) {
        document.getElementById("chat-input").value = prompt;
        handleSendMessage();
      }
    });
  });

  // Action Confirmation Dialog
  const dialog = document.getElementById("action-confirm-dialog");
  document.getElementById("cancel-action-btn")?.addEventListener("click", () => {
    pendingConsequentialAction = null;
    dialog.close();
  });
  document.getElementById("confirm-action-btn")?.addEventListener("click", executePendingAction);

  loadConversations();
  loadUsage();
}

async function loadConversations() {
  const container = document.getElementById("conversations-list");
  try {
    const res = await api.get("/api/ai-assistant/conversations");
    const list = res.data || [];

    if (list.length === 0) {
      container.innerHTML = '<p class="muted" style="font-size: 0.85rem; padding: 10px;">No saved conversations.</p>';
      return;
    }

    container.innerHTML = list.map((c) => `
      <div class="conversation-item ${c.id === currentConversationId ? 'active' : ''}" onclick="selectConversation(${c.id})">
        <span class="conversation-title">${escapeHtml(c.title || "Chat")}</span>
        <div class="conversation-meta">
          <span>${escapeHtml(c.contextType || "GENERAL")}</span>
          <span>${formatDate(c.updatedAt)}</span>
        </div>
      </div>
    `).join("");
  } catch (err) {
    container.innerHTML = `<p class="muted" style="font-size: 0.85rem; padding: 10px;">${escapeHtml(err.message || "Failed to load chats")}</p>`;
  }
}

window.selectConversation = async function(id) {
  currentConversationId = id;
  loadConversations();

  const viewport = document.getElementById("messages-viewport");
  viewport.innerHTML = '<div class="state-box"><div class="spinner"></div><p>Loading messages...</p></div>';

  try {
    const res = await api.get(`/api/ai-assistant/conversations/${id}`);
    const data = res.data;
    document.getElementById("active-chat-title").textContent = data.title || "Conversation";

    const messages = data.messages || [];
    if (messages.length === 0) {
      viewport.innerHTML = '<div class="state-box"><p>No messages in this chat. Ask anything below!</p></div>';
      return;
    }

    viewport.innerHTML = messages.map((m) => renderMessageBubble(m.role, m.content, m.id, [], [])).join("");
    scrollToBottom();
  } catch (err) {
    viewport.innerHTML = `<div class="state-box"><p>${escapeHtml(err.message || "Failed to load conversation")}</p></div>`;
  }
};

async function handleSendMessage() {
  const input = document.getElementById("chat-input");
  const sendBtn = document.getElementById("send-btn");
  const text = input.value.trim();

  if (!text) return;

  input.value = "";
  sendBtn.disabled = true;

  const viewport = document.getElementById("messages-viewport");
  if (viewport.querySelector(".state-box")) {
    viewport.innerHTML = "";
  }

  // Append user bubble immediately
  viewport.innerHTML += renderMessageBubble("USER", text, null, [], []);
  scrollToBottom();

  // Temporary thinking bubble
  const thinkingId = "thinking-" + Date.now();
  viewport.innerHTML += `
    <div id="${thinkingId}" class="message-bubble assistant">
      <div class="bubble-avatar">🤖</div>
      <div class="bubble-content"><div class="spinner"></div> Copilot is analyzing and generating guidance...</div>
    </div>
  `;
  scrollToBottom();

  try {
    const res = await api.post("/api/ai-assistant/chat", {
      message: text,
      conversationId: currentConversationId
    });

    const data = res.data;
    currentConversationId = data.conversationId;

    // Replace thinking bubble
    const thinkingElem = document.getElementById(thinkingId);
    if (thinkingElem) {
      thinkingElem.outerHTML = renderMessageBubble("ASSISTANT", data.message, data.messageId, data.actions, data.references);
    }

    updateUsageBadge(data.usageToday, data.dailyLimit);
    await loadConversations();
    scrollToBottom();
  } catch (err) {
    const thinkingElem = document.getElementById(thinkingId);
    if (thinkingElem) {
      thinkingElem.outerHTML = `
        <div class="message-bubble assistant">
          <div class="bubble-avatar">⚠️</div>
          <div class="bubble-content" style="border-color: #ef4444; color: #fca5a5;">
            ${escapeHtml(err.message || "Failed to get AI response. Please try again.")}
          </div>
        </div>
      `;
    }
  } finally {
    sendBtn.disabled = false;
  }
}

function renderMessageBubble(role, content, messageId, actions, references) {
  const isUser = role === "USER";
  const avatar = isUser ? "👤" : "🤖";
  const bubbleClass = isUser ? "user" : "assistant";

  let html = `
    <div class="message-bubble ${bubbleClass}">
      <div class="bubble-avatar">${avatar}</div>
      <div class="bubble-content">
        <div>${formatMarkdown(content)}</div>
  `;

  // Render Action Proposals
  if (actions && actions.length > 0) {
    html += '<div class="bubble-actions">';
    actions.forEach((act) => {
      if (act.consequential) {
        html += `<button class="nav-btn primary-btn" style="font-size: 0.8rem; padding: 4px 10px;" onclick="promptConfirmAction('${escapeHtml(act.actionType)}', '${escapeHtml(act.title)}', '${escapeHtml(act.description)}', ${escapeHtml(JSON.stringify(act.payload))})">⚡ ${escapeHtml(act.title)}</button>`;
      } else if (act.payload && act.payload.url) {
        html += `<a class="nav-btn" href="${act.payload.url}" style="font-size: 0.8rem; padding: 4px 10px;">&rarr; ${escapeHtml(act.title)}</a>`;
      }
    });
    html += '</div>';
  }

  // Render Verified Platform References
  if (references && references.length > 0) {
    html += '<div style="margin-top: 10px; display: flex; flex-direction: column; gap: 4px;">';
    references.forEach((ref) => {
      html += `
        <a class="bubble-ref-card" href="${ref.url}">
          <div>
            <span style="font-weight: 600; font-size: 0.88rem; color: #93c5fd;">${escapeHtml(ref.title)}</span>
            <span class="muted" style="font-size: 0.75rem; display: block;">${escapeHtml(ref.subtitle)}</span>
          </div>
          <span style="font-size: 0.85rem; color: #60a5fa;">&rarr;</span>
        </a>
      `;
    });
    html += '</div>';
  }

  // Feedback buttons for assistant messages
  if (!isUser && messageId) {
    html += `
      <div class="bubble-feedback">
        <span>Was this helpful?</span>
        <button class="feedback-btn" onclick="submitFeedback(${messageId}, 'THUMBS_UP', this)">👍</button>
        <button class="feedback-btn" onclick="submitFeedback(${messageId}, 'THUMBS_DOWN', this)">👎</button>
      </div>
    `;
  }

  html += `
      </div>
    </div>
  `;

  return html;
}

window.promptConfirmAction = function(actionType, title, desc, payload) {
  pendingConsequentialAction = { actionType, payload };
  document.getElementById("confirm-dialog-title").textContent = "Confirm: " + title;
  document.getElementById("confirm-dialog-desc").textContent = desc + " Are you sure you want to proceed?";
  document.getElementById("action-confirm-dialog").showModal();
};

async function executePendingAction() {
  if (!pendingConsequentialAction) return;

  const btn = document.getElementById("confirm-action-btn");
  btn.disabled = true;
  const dialog = document.getElementById("action-confirm-dialog");

  try {
    const res = await api.post("/api/ai-assistant/actions/confirm", {
      actionType: pendingConsequentialAction.actionType,
      payload: pendingConsequentialAction.payload
    });

    dialog.close();
    showToast(res.data.message || "Action executed successfully!");
    pendingConsequentialAction = null;
  } catch (err) {
    showToast(err.message || "Failed to execute action.");
  } finally {
    btn.disabled = false;
  }
}

window.submitFeedback = async function(messageId, rating, btn) {
  try {
    await api.post(`/api/ai-assistant/messages/${messageId}/feedback`, { rating: rating });
    btn.parentElement.innerHTML = '<span style="color: #4ade80;">✓ Thank you for your feedback!</span>';
  } catch {
    showToast("Failed to submit feedback.");
  }
};

async function startNewChat() {
  currentConversationId = null;
  document.getElementById("active-chat-title").textContent = "New Conversation";
  document.getElementById("messages-viewport").innerHTML = `
    <div class="state-box" style="margin: auto; max-width: 500px;">
      <h3 style="color: #93c5fd; margin-top: 0;">How can I help you today?</h3>
      <p style="font-size: 0.9rem; color: #cbd5e1;">Ask anything about your roadmap, coding prep, resume review, or active opportunities.</p>
    </div>
  `;
  await loadConversations();
}

async function archiveCurrentChat() {
  if (!currentConversationId) return;
  try {
    await api.post(`/api/ai-assistant/conversations/${currentConversationId}/archive`, {});
    showToast("Conversation archived.");
    await startNewChat();
  } catch (err) {
    showToast(err.message || "Failed to archive.");
  }
}

async function deleteCurrentChat() {
  if (!currentConversationId) return;
  if (!confirm("Are you sure you want to delete this conversation?")) return;
  try {
    await api.delete(`/api/ai-assistant/conversations/${currentConversationId}`);
    showToast("Conversation deleted.");
    await startNewChat();
  } catch (err) {
    showToast(err.message || "Failed to delete.");
  }
}

async function loadUsage() {
  try {
    const res = await api.get("/api/ai/mentor/usage");
    updateUsageBadge(res.data.usedToday, res.data.dailyLimit);
  } catch {}
}

function updateUsageBadge(used, limit) {
  const badge = document.getElementById("usage-badge");
  if (badge && used !== undefined && limit !== undefined) {
    badge.textContent = `Tokens / Requests: ${used}/${limit}`;
  }
}

function scrollToBottom() {
  const viewport = document.getElementById("messages-viewport");
  viewport.scrollTop = viewport.scrollHeight;
}

function formatMarkdown(text) {
  if (!text) return "";
  let s = escapeHtml(text);
  s = s.replace(/\*\*(.*?)\*\*/g, "<strong>$1</strong>");
  s = s.replace(/\*(.*?)\*/g, "<em>$1</em>");
  s = s.replace(/`([^`]+)`/g, "<code>$1</code>");
  s = s.replace(/\n/g, "<br/>");
  return s;
}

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
