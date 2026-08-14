let currentConversation = null;
async function loadConversations() {
  try {
    const list = (await api.get("/api/community/conversations")).data;
    document.getElementById("conversation-list").innerHTML = (list || []).map((c) => `<button data-conv="${c.id}">Conversation #${c.id}${c.unread ? " · " + c.unread + " unread" : ""}</button>`).join("") || `<div class="empty">No conversations yet. Connect with someone to start a conversation.</div>`;
    document.querySelectorAll("[data-conv]").forEach((b) => b.onclick = () => { currentConversation = b.dataset.conv; loadMessages(); });
  } catch (e) { toast(e.message); }
}
async function loadMessages() {
  if (!currentConversation) return;
  const page = (await api.get(`/api/community/conversations/${currentConversation}/messages`)).data;
  document.getElementById("message-list").innerHTML = (page.content || []).map((m) => `<article class="message"><p>${h(m.content)}</p><div class="muted">Sender ${h(m.senderId)} · ${new Date(m.sentAt).toLocaleString()}</div></article>`).join("") || `<div class="empty">No messages yet.</div>`;
}
document.getElementById("send-btn").onclick = async () => {
  if (!currentConversation) return toast("Select a conversation first.");
  try { await api.post(`/api/community/conversations/${currentConversation}/messages`, { message: document.getElementById("message-text").value }); document.getElementById("message-text").value = ""; loadMessages(); }
  catch (e) { toast(e.message); }
};
loadConversations();
