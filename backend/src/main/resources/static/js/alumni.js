async function loadAlumni() {
  const params = new URLSearchParams();
  const skill = document.getElementById("skill").value.trim();
  if (skill) params.set("skill", skill);
  try {
    const page = (await api.get("/api/community/alumni?" + params)).data;
    document.getElementById("alumni-list").innerHTML = (page.content || []).map(personCard).join("") || `<div class="empty">No alumni matching your filters.</div>`;
    bindCommunityActions();
  } catch (e) { toast(e.message); }
}
document.getElementById("search-btn").onclick = loadAlumni;
loadAlumni();
