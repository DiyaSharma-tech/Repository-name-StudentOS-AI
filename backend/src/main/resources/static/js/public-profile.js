async function loadProfile() {
  const id = new URLSearchParams(location.search).get("id");
  if (!id) location.href = "/people.html";
  try {
    const p = (await api.get(`/api/community/users/${id}`)).data;
    document.getElementById("profile-root").innerHTML = `
      <h1>${h(p.name)}</h1>
      <p class="muted">${h(p.category)}${p.headline ? " · " + h(p.headline) : ""}</p>
      <p>${h(p.education || "")}${p.graduationYear ? " · Graduated " + h(p.graduationYear) : ""}</p>
      <p>${h(p.company || "")}</p>
      <div>${skills(p.skills)}</div>
      <div class="row"><button data-connect="${p.id}">Connect</button><button data-follow="${p.id}">Follow</button>${p.availableForMentorship ? `<button data-mentor="${p.id}">Request mentorship</button>` : ""}</div>`;
    bindCommunityActions();
  } catch (e) { document.getElementById("profile-root").innerHTML = `<div class="empty">${h(e.message)}</div>`; }
}
loadProfile();
