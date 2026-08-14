async function loadMentorship() {
  try {
    const mentors = (await api.get("/api/community/mentors")).data;
    document.getElementById("mentor-list").innerHTML = (mentors.content || []).map(personCard).join("") || `<div class="empty">No mentors matching your current goals were found.</div>`;
    const requests = (await api.get("/api/community/mentorship/requests")).data;
    document.getElementById("request-list").innerHTML = (requests || []).map((r) => `<article class="person"><strong>#${r.id}</strong> ${h(r.status)}<div class="row"><button data-accept="${r.id}">Accept</button><button data-reject="${r.id}">Reject</button><button data-cancel="${r.id}">Cancel</button></div></article>`).join("") || `<div class="empty">No mentorship requests.</div>`;
    bindCommunityActions();
    document.querySelectorAll("[data-accept]").forEach((b) => b.onclick = () => api.post(`/api/community/mentorship/${b.dataset.accept}/accept`, {}).then(loadMentorship).catch((e) => toast(e.message)));
    document.querySelectorAll("[data-reject]").forEach((b) => b.onclick = () => api.post(`/api/community/mentorship/${b.dataset.reject}/reject`, {}).then(loadMentorship).catch((e) => toast(e.message)));
    document.querySelectorAll("[data-cancel]").forEach((b) => b.onclick = () => api.post(`/api/community/mentorship/${b.dataset.cancel}/cancel`, {}).then(loadMentorship).catch((e) => toast(e.message)));
  } catch (e) { toast(e.message); }
}
document.getElementById("save-profile").onclick = async () => {
  const headlineEl = document.getElementById("headline");
  const bioEl = document.getElementById("bio");
  const topicsEl = document.getElementById("topics");
  try { await api.post("/api/community/mentors/profile", { headline: headlineEl.value, bio: bioEl.value, topics: topicsEl.value.split(",").map((x) => x.trim()).filter(Boolean), active: true }); toast("Mentorship profile saved"); loadMentorship(); }
  catch (e) { toast(e.message); }
};
loadMentorship();
