if (!auth.requireAuthentication()) {
  // redirected
} else {
  initCommunities();
}

let activeCategory = "ALL";
let currentSearch = "";
let currentPage = 0;
let totalPages = 1;

function initCommunities() {
  document.getElementById("logout-btn")?.addEventListener("click", () => auth.logout());

  // Category filters
  document.querySelectorAll(".category-chip").forEach((btn) => {
    btn.addEventListener("click", () => {
      document.querySelectorAll(".category-chip").forEach((b) => b.classList.remove("active"));
      btn.classList.add("active");
      activeCategory = btn.dataset.category;
      currentPage = 0;
      loadCommunities();
    });
  });

  // Search input debounced
  const searchInput = document.getElementById("community-search");
  let searchTimeout = null;
  searchInput.addEventListener("input", () => {
    clearTimeout(searchTimeout);
    searchTimeout = setTimeout(() => {
      currentSearch = searchInput.value.trim();
      currentPage = 0;
      loadCommunities();
    }, 350);
  });

  document.getElementById("search-btn")?.addEventListener("click", () => {
    currentSearch = searchInput.value.trim();
    currentPage = 0;
    loadCommunities();
  });

  // Modal setup
  const modal = document.getElementById("create-modal");
  document.getElementById("open-create-community-modal")?.addEventListener("click", () => modal.showModal());
  document.getElementById("close-modal-btn")?.addEventListener("click", () => modal.close());
  document.getElementById("cancel-modal-btn")?.addEventListener("click", () => modal.close());

  document.getElementById("create-community-form")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const f = new FormData(e.target);
    try {
      await api.post("/api/communities", {
        name: f.get("name"),
        category: f.get("category"),
        description: f.get("description"),
        rules: f.get("rules"),
        visibility: "PUBLIC"
      });
      modal.close();
      e.target.reset();
      showToast("Community created successfully!");
      await loadCommunities();
    } catch (err) {
      showToast(err.message || "Failed to create community.");
    }
  });

  loadCommunities();
}

async function loadCommunities() {
  const container = document.getElementById("communities-grid");
  container.innerHTML = '<div class="state-box"><div class="spinner"></div><p>Loading communities...</p></div>';

  try {
    const catParam = activeCategory !== "ALL" ? `&category=${encodeURIComponent(activeCategory)}` : "";
    const searchParam = currentSearch ? `&search=${encodeURIComponent(currentSearch)}` : "";
    const pageParam = `&page=${currentPage}&size=12`;

    const res = await api.get(`/api/communities?${catParam}${searchParam}${pageParam}`);
    const pageData = res.data;
    const list = pageData.content || [];
    totalPages = pageData.totalPages || 1;

    if (list.length === 0) {
      container.innerHTML = `
        <div class="state-box" style="grid-column: 1 / -1;">
          <p>No communities found.</p>
        </div>
      `;
      renderPagination();
      return;
    }

    container.innerHTML = list.map((c) => {
      const isMember = c.isMember;
      const joinLabel = isMember ? "Joined ✓" : "Join Community";
      const joinClass = isMember ? "nav-btn" : "nav-btn primary-btn";

      return `
        <div class="post-card" style="display: flex; flex-direction: column; justify-content: space-between;">
          <div>
            <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px;">
              <span class="category-badge">${escapeHtml(c.category)}</span>
              <span class="muted" style="font-size: 0.8rem;">${c.memberCount} members · ${c.postCount} posts</span>
            </div>
            <a href="/community-details.html?id=${c.id}" class="post-title" style="font-size: 1.1rem;">${escapeHtml(c.name)}</a>
            <p class="muted" style="font-size: 0.88rem; margin-top: 6px; line-height: 1.5;">${escapeHtml(c.description || "No description provided.")}</p>
          </div>

          <div style="display: flex; justify-content: space-between; align-items: center; margin-top: 16px; padding-top: 12px; border-top: 1px solid rgba(255,255,255,0.05);">
            <a class="nav-btn" href="/community-details.html?id=${c.id}">View Posts &rarr;</a>
            <button class="${joinClass}" onclick="toggleJoinCommunity(${c.id}, this)">${joinLabel}</button>
          </div>
        </div>
      `;
    }).join("");

    renderPagination();
  } catch (err) {
    container.innerHTML = `<div class="state-box" style="grid-column: 1 / -1;"><p>${escapeHtml(err.message || "Failed to load")}</p></div>`;
  }
}

window.toggleJoinCommunity = async function(id, btn) {
  const isJoined = btn.textContent.includes("Joined");
  try {
    if (isJoined) {
      await api.post(`/api/communities/${id}/leave`, {});
      btn.className = "nav-btn primary-btn";
      btn.textContent = "Join Community";
      showToast("Left community.");
    } else {
      await api.post(`/api/communities/${id}/join`, {});
      btn.className = "nav-btn";
      btn.textContent = "Joined ✓";
      showToast("Joined community!");
    }
  } catch (err) {
    showToast(err.message || "Action failed.");
  }
};

function renderPagination() {
  const container = document.getElementById("pagination-controls");
  if (totalPages <= 1) {
    container.innerHTML = "";
    return;
  }

  container.innerHTML = `
    <button class="nav-btn" ${currentPage === 0 ? "disabled" : ""} onclick="changePage(${currentPage - 1})">&larr; Previous</button>
    <span class="muted" style="align-self: center; font-size: 0.9rem;">Page ${currentPage + 1} of ${totalPages}</span>
    <button class="nav-btn" ${currentPage >= totalPages - 1 ? "disabled" : ""} onclick="changePage(${currentPage + 1})">Next &rarr;</button>
  `;
}

window.changePage = function(page) {
  currentPage = Math.max(0, Math.min(page, totalPages - 1));
  loadCommunities();
  window.scrollTo({ top: 0, behavior: "smooth" });
};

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
