const noticeBox = document.getElementById("notice-box");
const changePasswordForm = document.getElementById("change-password-form");
const sessionsList = document.getElementById("sessions-list");
const revokeAllBtn = document.getElementById("revoke-all-btn");
const deactivateBtn = document.getElementById("deactivate-btn");

function showNotice(msg, isError = false) {
  noticeBox.style.display = "block";
  noticeBox.textContent = msg;
  noticeBox.style.background = isError ? "rgba(239, 68, 68, 0.15)" : "rgba(34, 197, 94, 0.15)";
  noticeBox.style.border = isError ? "1px solid #ef4444" : "1px solid #22c55e";
  noticeBox.style.color = isError ? "#f87171" : "#4ade80";
  setTimeout(() => { noticeBox.style.display = "none"; }, 5000);
}

async function loadUserData() {
  try {
    const user = await auth.getCurrentUser();
    document.getElementById("user-email-text").textContent = user.email || "No email";
    document.getElementById("user-phone-text").textContent = user.phone || "No phone";
    
    const emailBadge = document.getElementById("email-badge");
    if (user.emailVerified) {
      emailBadge.className = "badge badge-verified";
      emailBadge.textContent = "Verified";
    } else {
      emailBadge.className = "badge badge-unverified";
      emailBadge.textContent = "Unverified";
    }

    const phoneBadge = document.getElementById("phone-badge");
    if (user.phoneVerified) {
      phoneBadge.className = "badge badge-verified";
      phoneBadge.textContent = "Verified";
    } else {
      phoneBadge.className = "badge badge-unverified";
      phoneBadge.textContent = "Unverified";
    }
  } catch (err) {
    showNotice(err.message, true);
  }
}

async function loadSessions() {
  try {
    const res = await api.get("/api/auth/sessions");
    const list = res.data || [];
    if (!list.length) {
      sessionsList.innerHTML = `<p style="color:#94a3b8; font-size:0.9rem;">No active sessions found.</p>`;
      return;
    }
    sessionsList.innerHTML = list.map(s => `
      <div class="session-item">
        <div>
          <div style="display:flex; align-items:center; gap:8px;">
            <strong style="color:#f8fafc;">Session #${s.id}</strong>
            ${s.isCurrent ? `<span class="badge badge-current">Current Device</span>` : ""}
          </div>
          <p style="color:#64748b; font-size:0.8rem; margin:4px 0 0;">
            Created: ${new Date(s.createdAt).toLocaleString()} | Expires: ${new Date(s.expiresAt).toLocaleDateString()}
          </p>
        </div>
      </div>
    `).join("");
  } catch (err) {
    sessionsList.innerHTML = `<p style="color:#f87171; font-size:0.9rem;">Unable to load sessions.</p>`;
  }
}

changePasswordForm.addEventListener("submit", async (e) => {
  e.preventDefault();
  const currentPassword = document.getElementById("current-password").value;
  const newPassword = document.getElementById("new-password").value;
  const confirmNewPassword = document.getElementById("confirm-new-password").value;

  if (newPassword !== confirmNewPassword) {
    showNotice("New passwords do not match", true);
    return;
  }
  if (newPassword.length < 6) {
    showNotice("New password must be at least 6 characters", true);
    return;
  }

  try {
    await api.post("/api/auth/change-password", { currentPassword, newPassword });
    showNotice("Password changed successfully! All other sessions have been terminated.");
    changePasswordForm.reset();
    await loadSessions();
  } catch (err) {
    showNotice(err.message, true);
  }
});

revokeAllBtn.addEventListener("click", async () => {
  if (!confirm("Are you sure you want to revoke all active login sessions? You will need to log in again on other devices.")) return;
  try {
    await api.post("/api/auth/sessions/revoke-all");
    showNotice("All sessions have been revoked.");
    await loadSessions();
  } catch (err) {
    showNotice(err.message, true);
  }
});

deactivateBtn.addEventListener("click", async () => {
  const pwd = prompt("Enter your password to confirm account deactivation:");
  if (!pwd) return;
  const reason = prompt("Optional reason for deactivating:") || "User requested deactivation";
  try {
    await api.post("/api/auth/deactivate", { password: pwd, reason });
    alert("Your account has been deactivated. You will now be redirected.");
    auth.logout();
  } catch (err) {
    showNotice(err.message, true);
  }
});

(async function init() {
  if (!auth.requireAuthentication()) return;
  await loadUserData();
  await loadSessions();
})();
