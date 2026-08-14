async function loadPeople() {
  const params = new URLSearchParams();
  const search = document.getElementById("search").value.trim();
  const category = document.getElementById("category").value;
  if (search) params.set("search", search);
  if (category) params.set("category", category);
  try {
    const page = (await api.get("/api/community/people?" + params)).data;
    document.getElementById("people-list").innerHTML = (page.content || []).map(personCard).join("") || `<div class="empty">No people found.</div>`;
    bindCommunityActions();
  } catch (e) { toast(e.message); }
}
document.getElementById("search-btn").onclick = loadPeople;
loadPeople();
