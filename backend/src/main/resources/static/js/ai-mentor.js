if (!auth.requireAuthentication()) {
  // redirected to login
} else {
  initMentor();
}

let currentConversationId = null;
let busy = false;

const MAX_MESSAGE_LENGTH = 4000;

const ACTION_LINKS = {
  OPEN_ROADMAP: "/roadmap.html",
  OPEN_CODING: "/coding.html",
  OPEN_RESUME: "/resume.html",
  OPEN_CLASSROOM: "/classroom.html",
  OPEN_DASHBOARD: "/dashboard.html",
  OPEN_PROFILE: "/profile.html",
  START_INTERVIEW: "/interview.html",
};

function initMentor() {
  const input = document.getElementById("message-input");
  input.maxLength = MAX_MESSAGE_LENGTH;
  bindEvents();
  loadUsage();
  loadConversations();
  prefillFromQuery();
}

function bindEvents() {
  document.getElementById("logout-btn").addEventListener("click", () => auth.logout());
  document.getElementById("new-chat-btn").addEventListener("click", () => {
    startNewChat();
    closeDrawer();
  });
  document.getElementById("clear-chat-btn").addEventListener("click", () => startNewChat());
  document.getElementById("chat-form").addEventListener("submit", (e) => {
    e.preventDefault();
    sendMessage();
  });

  const input = document.getElementById("message-input");
  input.addEventListener("keydown", (e) => {
    if (e.key === "Enter" && !e.shiftKey) {
      e.preventDefault();
      sendMessage();
    }
  });
  input.addEventListener("input", () => autoResize(input));

  document.getElementById("quick-chips").addEventListener("click", (e) => {
    const chip = e.target.closest(".chip");
    if (!chip) return;
    input.value = chip.dataset.q;
    autoResize(input);
    input.focus();
  });

  const menuBtn = document.getElementById("menu-btn");
  menuBtn.addEventListener("click", () => document.getElementById("ai-sidebar").classList.toggle("open"));
  document.getElementById("drawer-backdrop").addEventListener("click", closeDrawer);
}

function closeDrawer() {
  document.getElementById("ai-sidebar").classList.remove("open");
}

function prefillFromQuery() {
  const q = new URLSearchParams(window.location.search).get("q");
  const input = document.getElementById("message-input");
  if (q) {
    input.value = q;
    autoResize(input);
    input.focus();
  }
}

function autoResize(el) {
  el.style.height = "auto";
  el.style.height = Math.min(el.scrollHeight, 140) + "px";
}

function scrollIfNearBottom() {
  const windowEl = document.getElementById("chat-window");
  const nearBottom = windowEl.scrollHeight - windowEl.scrollTop - windowEl.clientHeight < 150;
  if (nearBottom) windowEl.scrollTop = windowEl.scrollHeight;
}

/* ---------- usage ---------- */

async function loadUsage() {
  try {
    const res = await api.get("/api/ai/mentor/usage");
    const u = res.data;
    const pct = u.dailyLimit > 0 ? Math.min(100, Math.round((u.usageToday / u.dailyLimit) * 100)) : 0;
    document.getElementById("usage-fill").style.width = pct + "%";
    const label = u.enabled
      ? u.usageToday + " of " + u.dailyLimit + " requests used today"
      : "Mentor is temporarily unavailable";
    document.getElementById("usage-label").textContent = label;
    document.getElementById("usage-note").textContent = label;
  } catch (err) {
    document.getElementById("usage-label").textContent = "Usage info unavailable";
  }
}

/* ---------- conversations ---------- */

async function loadConversations() {
  const listEl = document.getElementById("conversation-list");
  try {
    const res = await api.get("/api/ai/conversations");
    const list = res.data;
    listEl.innerHTML = "";
    if (!list || list.length === 0) {
      listEl.innerHTML = '<p class="sidebar-empty">No conversations yet. Start a new chat!</p>';
      return;
    }
    let lastDay = null;
    list.forEach((conv) => {
      const day = dayLabel(conv.updatedAt);
      if (day !== lastDay) {
        lastDay = day;
        const header = document.createElement("div");
        header.className = "day-group";
        header.textContent = day;
        listEl.appendChild(header);
      }
      listEl.appendChild(renderConversationItem(conv));
    });
  } catch (err) {
    listEl.innerHTML = '<p class="sidebar-empty">Could not load conversations.</p>';
  }
}

function dayLabel(iso) {
  if (!iso) return "";
  const d = new Date(iso);
  if (isNaN(d.getTime())) return "";
  const now = new Date();
  const startOfDay = (x) => new Date(x.getFullYear(), x.getMonth(), x.getDate()).getTime();
  const diffDays = Math.round((startOfDay(now) - startOfDay(d)) / 86400000);
  if (diffDays === 0) return "Today";
  if (diffDays === 1) return "Yesterday";
  if (diffDays < 7) return d.toLocaleDateString(undefined, { weekday: "long" });
  return d.toLocaleDateString(undefined, { month: "long", year: "numeric" });
}

function renderConversationItem(conv) {
  const item = document.createElement("div");
  item.className = "conv-item" + (conv.id === currentConversationId ? " active" : "");
  const when = formatTime(conv.updatedAt);

  const body = document.createElement("div");
  body.className = "conv-body";
  const title = document.createElement("div");
  title.className = "conv-title";
  title.textContent = conv.title;
  const meta = document.createElement("div");
  meta.className = "conv-meta";
  meta.textContent = conv.contextType + " · " + when;
  body.appendChild(title);
  body.appendChild(meta);
  item.appendChild(body);

  item.addEventListener("click", () => {
    openConversation(conv.id);
    closeDrawer();
  });

  const del = document.createElement("button");
  del.className = "conv-delete";
  del.title = "Delete conversation";
  del.textContent = "×";
  del.addEventListener("click", (e) => {
    e.stopPropagation();
    deleteConversation(conv.id);
  });
  item.appendChild(del);
  return item;
}

function formatTime(iso) {
  if (!iso) return "";
  const d = new Date(iso);
  if (isNaN(d.getTime())) return "";
  return d.toLocaleDateString(undefined, { month: "short", day: "numeric" }) +
    " " + d.toLocaleTimeString(undefined, { hour: "2-digit", minute: "2-digit" });
}

function startNewChat() {
  currentConversationId = null;
  document.getElementById("chat-window").innerHTML = "";
  const empty = document.getElementById("chat-empty");
  document.getElementById("chat-window").appendChild(empty);
  empty.classList.remove("hidden");
  document.getElementById("chat-title").textContent = "AI Mentor";
  refreshConversationList();
}

async function openConversation(id) {
  currentConversationId = id;
  const windowEl = document.getElementById("chat-window");
  windowEl.innerHTML = "";
  busy = true;
  try {
    const res = await api.get("/api/ai/conversations/" + id);
    const detail = res.data;
    document.getElementById("chat-title").textContent = detail.title;
    (detail.messages || []).forEach((m) => {
      windowEl.appendChild(renderMessage(m.role.toLowerCase() === "user", m.content));
    });
    windowEl.scrollTop = windowEl.scrollHeight;
  } catch (err) {
    windowEl.innerHTML = '<p class="muted small">Could not load conversation.</p>';
  } finally {
    busy = false;
    refreshConversationList();
  }
}

async function deleteConversation(id) {
  if (!confirm("Delete this conversation?")) return;
  try {
    await api.request("/api/ai/conversations/" + id, { method: "DELETE" });
    if (currentConversationId === id) startNewChat();
    else refreshConversationList();
  } catch (err) {
    alert(err.message);
  }
}

function refreshConversationList() {
  loadConversations();
}

/* ---------- chat ---------- */

function appendMessage(isUser, content) {
  const empty = document.getElementById("chat-empty");
  if (empty && empty.parentElement) empty.remove();
  const windowEl = document.getElementById("chat-window");
  windowEl.appendChild(renderMessage(isUser, content));
  windowEl.scrollTop = windowEl.scrollHeight;
}

function renderMessage(isUser, content) {
  const wrap = document.createElement("div");
  wrap.className = "msg " + (isUser ? "user" : "assistant");

  const avatar = document.createElement("div");
  avatar.className = "msg-avatar";
  avatar.textContent = isUser ? "You" : "AI";
  wrap.appendChild(avatar);

  const bubble = document.createElement("div");
  bubble.className = "msg-bubble";
  const text = document.createElement("div");
  text.className = "msg-text";
  text.innerHTML = renderMarkdown(content);
  bubble.appendChild(text);
  wrap.appendChild(bubble);
  return wrap;
}

function showTyping() {
  const empty = document.getElementById("chat-empty");
  if (empty && empty.parentElement) empty.remove();
  const windowEl = document.getElementById("chat-window");
  const typing = document.createElement("div");
  typing.className = "msg assistant typing";
  typing.id = "typing-indicator";
  typing.innerHTML = '<span></span><span></span><span></span>';
  windowEl.appendChild(typing);
  windowEl.scrollTop = windowEl.scrollHeight;
}

function removeTyping() {
  const typing = document.getElementById("typing-indicator");
  if (typing) typing.remove();
}

async function sendMessage() {
  const input = document.getElementById("message-input");
  const message = input.value.trim();
  if (!message || busy) return;

  busy = true;
  const sendBtn = document.getElementById("send-btn");
  sendBtn.disabled = true;
  input.value = "";
  autoResize(input);

  appendMessage(true, message);
  showTyping();

  try {
    const res = await api.post("/api/ai/mentor/chat", {
      conversationId: currentConversationId,
      message,
    });
    const data = res.data;
    currentConversationId = data.conversationId;
    document.getElementById("chat-title").textContent = "AI Mentor";
    removeTyping();
    appendReply(data);
    loadUsage();
    refreshConversationList();
  } catch (err) {
    removeTyping();
    appendMessage(false, "**Something went wrong:** " + escapeHtml(err.message));
  } finally {
    busy = false;
    sendBtn.disabled = false;
    input.focus();
  }
}

function appendReply(data) {
  const wrap = document.createElement("div");
  wrap.className = "msg assistant";
  const avatar = document.createElement("div");
  avatar.className = "msg-avatar";
  avatar.textContent = "AI";
  wrap.appendChild(avatar);

  const bubble = document.createElement("div");
  bubble.className = "msg-bubble";
  const text = document.createElement("div");
  text.className = "msg-text";
  text.innerHTML = renderMarkdown(data.content);
  bubble.appendChild(text);

  const actions = (data.suggestedActions || []).filter((a) => ACTION_LINKS[a.type]);
  if (actions.length > 0) {
    const actionRow = document.createElement("div");
    actionRow.className = "msg-actions";
    actions.forEach((a) => {
      const link = document.createElement("a");
      link.className = "action-btn";
      link.href = ACTION_LINKS[a.type];
      link.textContent = a.label;
      actionRow.appendChild(link);
    });
    bubble.appendChild(actionRow);
  }

  wrap.appendChild(bubble);
  document.getElementById("chat-window").appendChild(wrap);
  scrollIfNearBottom();
}

/* ---------- markdown-lite ---------- */

function escapeHtml(text) {
  return String(text ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}

function renderMarkdown(text) {
  const lines = escapeHtml(text).split("\n");
  const out = [];
  let inCode = false;
  let codeBuf = [];
  let listType = null;

  const closeList = () => {
    if (listType) {
      out.push("</" + listType + ">");
      listType = null;
    }
  };

  const flushCode = () => {
    if (!inCode) return;
    out.push("<pre><code>" + codeBuf.join("\n") + "</code></pre>");
    codeBuf = [];
    inCode = false;
  };

  for (const line of lines) {
    if (line.trim().startsWith("```")) {
      flushCode();
      if (inCode) { inCode = false; continue; }
      inCode = true;
      continue;
    }
    if (inCode) { codeBuf.push(line); continue; }

    const trimmed = line.trim();
    if (trimmed === "") { closeList(); continue; }

    let parsed = inlineFormat(trimmed);

    const heading = trimmed.match(/^(#{2,3})\s+(.*)$/);
    if (heading) {
      closeList();
      out.push("<h4>" + heading[2] + "</h4>");
      continue;
    }

    const bullet = trimmed.match(/^[-*]\s+(.*)$/);
    if (bullet) {
      if (listType !== "ul") { closeList(); listType = "ul"; out.push("<ul>"); }
      out.push("<li>" + inlineFormat(bullet[1]) + "</li>");
      continue;
    }

    const num = trimmed.match(/^\d+[.)]\s+(.*)$/);
    if (num) {
      if (listType !== "ol") { closeList(); listType = "ol"; out.push("<ol>"); }
      out.push("<li>" + inlineFormat(num[1]) + "</li>");
      continue;
    }

    closeList();
    out.push("<p>" + parsed + "</p>");
  }
  closeList();
  flushCode();
  return out.join("");
}

function inlineFormat(text) {
  return text
    .replace(/`([^`]+)`/g, "<code>$1</code>")
    .replace(/\*\*([^*]+)\*\*/g, "<strong>$1</strong>")
    .replace(/\*([^*]+)\*/g, "<em>$1</em>");
}
