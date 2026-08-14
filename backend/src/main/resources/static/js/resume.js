/* Resume module shared helpers (overview page + builder + analysis). */

function escapeHtml(value) {
  return String(value ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#39;");
}

function fmtDate(value) {
  if (!value) return "—";
  return String(value).slice(0, 10);
}

function formatDateTime(value) {
  if (!value) return "—";
  const d = new Date(value);
  if (isNaN(d.getTime())) return String(value);
  return d.toLocaleString();
}

function scoreClass(score) {
  if (score == null) return "score-neutral";
  if (score >= 80) return "score-good";
  if (score >= 60) return "score-ok";
  return "score-bad";
}

/* ---------- overview page ---------- */

async function loadResumes() {
  const list = await api.get("/api/resume");
  const container = document.getElementById("resume-list");
  const empty = document.getElementById("state-empty");
  if (!list.data || list.data.length === 0) {
    container.classList.add("hidden");
    empty.classList.remove("hidden");
    document.getElementById("resume-list-actions").classList.add("hidden");
    return;
  }
  empty.classList.add("hidden");
  container.classList.remove("hidden");
  document.getElementById("resume-list-actions").classList.remove("hidden");
  container.innerHTML = list.data.map((r) => `
    <article class="resume-card">
      <div class="resume-card-head">
        <div>
          <h3>${escapeHtml(r.title)}</h3>
          <p class="muted small">${escapeHtml(r.fullName || "—")} · Updated ${escapeHtml(fmtDate(r.updatedAt))} · v${r.versionCount}</p>
        </div>
        <div class="resume-card-actions">
          <a class="btn" href="/resume-builder.html?id=${r.id}">Edit</a>
          <a class="btn" href="/resume-analysis.html?id=${r.id}">Analyze</a>
          ${r.fileName ? `<button class="btn" data-download="${r.id}">Download</button>` : ""}
          <button class="btn btn-danger" data-delete="${r.id}">Delete</button>
        </div>
      </div>
      <div class="score-row">
        <span class="score-chip ${scoreClass(r.score)}">Score ${r.score ?? "—"}</span>
        <span class="score-chip ${scoreClass(r.atsScore)}">ATS ${r.atsScore ?? "—"}</span>
        <span class="score-chip score-neutral">${escapeHtml(r.status || "DRAFT")}</span>
      </div>
      ${r.analysis ? `
        <p class="small muted">Missing skills: ${(r.analysis.missingSkills || []).map(escapeHtml).join(", ") || "none detected"}</p>` : ""}
    </article>`).join("");

  container.querySelectorAll("[data-download]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      btn.disabled = true;
      try {
        const url = `/api/resume/${btn.dataset.download}/file`;
        const res = await fetch(url, { headers: { Authorization: `Bearer ${api.getToken()}` } });
        if (!res.ok) throw new Error("Unable to download the resume file.");
        const blob = await res.blob();
        const disposition = res.headers.get("Content-Disposition") || "";
        const match = disposition.match(/filename="?([^";]+)"?/);
        const a = document.createElement("a");
        a.href = URL.createObjectURL(blob);
        a.download = match ? match[1] : "resume";
        a.click();
        URL.revokeObjectURL(a.href);
      } catch (err) {
        showUploadMessage(err.message, true);
      } finally {
        btn.disabled = false;
      }
    });
  });

  container.querySelectorAll("[data-delete]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      if (!confirm("Delete this resume? This can't be undone.")) return;
      btn.disabled = true;
      try {
        await api.request(`/api/resume/${btn.dataset.delete}`, { method: "DELETE" });
        await loadResumes();
      } catch (err) {
        showUploadMessage(err.message, true);
        btn.disabled = false;
      }
    });
  });
}

function showUploadMessage(message, isError) {
  const el = document.getElementById("upload-message");
  el.textContent = message;
  el.classList.remove("hidden");
  el.classList.toggle("error", !!isError);
  setTimeout(() => el.classList.add("hidden"), 8000);
}

async function uploadResume(file) {
  const form = new FormData();
  form.append("file", file);
  const res = await fetch("/api/resume/upload", {
    method: "POST",
    headers: { Authorization: `Bearer ${api.getToken()}` },
    body: form,
  });
  const data = await res.json().catch(() => null);
  if (!res.ok) {
    throw new Error((data && data.message) || "Upload failed");
  }
  return data;
}

document.addEventListener("DOMContentLoaded", () => {
  const logoutBtn = document.getElementById("logout-btn");
  if (logoutBtn) logoutBtn.addEventListener("click", () => auth.logout());

  const uploadInput = document.getElementById("upload-input");
  if (uploadInput) {
    uploadInput.addEventListener("change", async () => {
      const file = uploadInput.files[0];
      if (!file) return;
      uploadInput.disabled = true;
      showUploadMessage(`Uploading ${file.name}...`);
      try {
        const result = await uploadResume(file);
        showUploadMessage(`Resume "${result.data.fileName || file.name}" uploaded. ${result.data.summary ? "Text extracted — review it in the builder." : "Some sections could not be detected automatically - add them manually."}`);
        await loadResumes();
      } catch (err) {
        showUploadMessage(err.message, true);
      } finally {
        uploadInput.disabled = false;
        uploadInput.value = "";
      }
    });
  }

  const retryBtn = document.getElementById("retry-btn");
  if (retryBtn) retryBtn.addEventListener("click", init);

  init();
});

async function init() {
  const loading = document.getElementById("state-loading");
  const error = document.getElementById("state-error");
  loading.classList.remove("hidden");
  error.classList.add("hidden");
  try {
    await loadResumes();
  } catch (err) {
    loading.classList.add("hidden");
    error.classList.remove("hidden");
    document.getElementById("error-message").textContent = err.message;
  } finally {
    loading.classList.add("hidden");
  }
}
