if (!auth.requireAuthentication()) {
  // redirected
}

document.addEventListener("click", (e) => {
  if (e.target && e.target.id === "logout-btn") auth.logout();
});

function h(value) {
  return String(value ?? "").replace(/[&<>"']/g, (c) => ({
    "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;",
  }[c]));
}

function toast(message) {
  const el = document.getElementById("toast");
  if (!el) return;
  el.textContent = message;
  el.classList.remove("hidden");
  clearTimeout(toast._t);
  toast._t = setTimeout(() => el.classList.add("hidden"), 3200);
}

function skills(list) {
  return (list || []).map((s) => `<span class="pill">${h(s)}</span>`).join("");
}

function personCard(p) {
  return `<article class="person">
    <a class="title" href="/public-profile.html?id=${p.id}">${h(p.name)}</a>
    <div class="muted">${h(p.category)}${p.headline ? " · " + h(p.headline) : ""}</div>
    <div>${skills(p.skills)}</div>
    <div class="row">
      <button data-connect="${p.id}">Connect</button>
      <button data-follow="${p.id}">${p.following ? "Following" : "Follow"}</button>
      ${p.availableForMentorship ? `<button data-mentor="${p.id}">Request mentorship</button>` : ""}
    </div>
  </article>`;
}

function postCard(p) {
  if (p.hidden) return "";
  const a = p.author || {};
  return `<article class="post">
    <div><a class="title" href="/public-profile.html?id=${a.id}">${h(a.name)}</a> <span class="pill">${h(p.postType)}</span></div>
    <p>${h(p.content)}</p>
    <div class="muted">${new Date(p.createdAt).toLocaleString()} · ${p.likeCount} likes · ${p.commentCount} comments</div>
    <div class="row">
      <a class="nav-btn" href="/post.html?id=${p.id}">Open</a>
      <button data-like="${p.id}">${p.liked ? "Unlike" : "Like"}</button>
      <button data-save="${p.id}">${p.saved ? "Saved" : "Save"}</button>
      <button data-share="${p.id}">Copy link</button>
    </div>
  </article>`;
}

async function bindCommunityActions(root = document) {
  root.querySelectorAll("[data-connect]").forEach((b) => b.onclick = async () => {
    b.disabled = true;
    try { await api.post(`/api/community/connections/${b.dataset.connect}`, { message: "I would like to connect." }); toast("Connection request sent"); }
    catch (e) { toast(e.message); } finally { b.disabled = false; }
  });
  root.querySelectorAll("[data-follow]").forEach((b) => b.onclick = async () => {
    b.disabled = true;
    try { await api.post(`/api/community/users/${b.dataset.follow}/follow`, {}); b.textContent = "Following"; }
    catch (e) { toast(e.message); } finally { b.disabled = false; }
  });
  root.querySelectorAll("[data-mentor]").forEach((b) => b.onclick = async () => {
    b.disabled = true;
    try { await api.post(`/api/community/mentors/${b.dataset.mentor}/request`, { message: "I would like mentorship guidance." }); toast("Mentorship request sent"); }
    catch (e) { toast(e.message); } finally { b.disabled = false; }
  });
  root.querySelectorAll("[data-like]").forEach((b) => b.onclick = async () => {
    try { await api.post(`/api/community/posts/${b.dataset.like}/like`, {}); toast("Liked"); } catch (e) { toast(e.message); }
  });
  root.querySelectorAll("[data-save]").forEach((b) => b.onclick = async () => {
    try { await api.post(`/api/community/posts/${b.dataset.save}/save`, {}); b.textContent = "Saved"; } catch (e) { toast(e.message); }
  });
  root.querySelectorAll("[data-share]").forEach((b) => b.onclick = async () => {
    await navigator.clipboard.writeText(`${location.origin}/post.html?id=${b.dataset.share}`);
    toast("Link copied");
  });
}
