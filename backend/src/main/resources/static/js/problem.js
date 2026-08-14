if (!auth.requireAuthentication()) {
  // redirected to login
} else {
  initProblem();
}

let problem = null;
let languages = [];
let selectedLanguageId = 1;
let currentFontSize = 14;
let lastExecutionResult = null;
let sampleCases = [];
let activeCaseIndex = 0;

function initProblem() {
  document.getElementById("logout-btn").addEventListener("click", () => auth.logout());
  document.getElementById("back-btn").addEventListener("click", () => {
    window.location.href = "/coding.html";
  });

  // Action Buttons
  document.getElementById("run-btn").addEventListener("click", () => execute(false));
  document.getElementById("submit-btn").addEventListener("click", () => execute(true));
  document.getElementById("run-custom-btn").addEventListener("click", () => execute(false, true));

  // Editor Actions
  document.getElementById("reset-code-btn").addEventListener("click", resetStarterCode);
  document.getElementById("copy-code-btn").addEventListener("click", copyEditorCode);
  document.getElementById("draft-save-btn").addEventListener("click", manualSaveDraft);

  // Settings & Fullscreen
  setupSettingsAndFullscreen();

  // Navigation (Prev/Next Problem)
  setupProblemNavigation();

  // Left Panel Tabs
  setupLeftTabs();

  // Bottom Console Tabs & Testcase Sub-tabs
  setupConsoleTabs();

  // AI Action Buttons
  setupAiButtons();

  // Editor keyboard events (Tab, Enter auto-indent, Line numbers)
  setupEditor();

  // Refresh history
  document.getElementById("refresh-history-btn").addEventListener("click", loadHistory);

  const params = new URLSearchParams(window.location.search);
  const id = parseInt(params.get("id") || "1", 10);
  loadProblem(id);
}

function setupProblemNavigation() {
  const prevBtn = document.getElementById("prev-prob-btn");
  const nextBtn = document.getElementById("next-prob-btn");

  prevBtn.addEventListener("click", () => {
    saveCurrentDraft();
    const currentId = problem ? problem.id : 1;
    const prevId = currentId > 1 ? currentId - 1 : 10;
    window.location.href = `/problem.html?id=${prevId}`;
  });

  nextBtn.addEventListener("click", () => {
    saveCurrentDraft();
    const currentId = problem ? problem.id : 1;
    const nextId = currentId < 10 ? currentId + 1 : 1;
    window.location.href = `/problem.html?id=${nextId}`;
  });
}

function setupSettingsAndFullscreen() {
  const settingsBtn = document.getElementById("settings-toggle-btn");
  const settingsModal = document.getElementById("settings-modal");
  const closeSettingsBtn = document.getElementById("close-settings-btn");
  const fontIncBtn = document.getElementById("font-inc-btn");
  const fontDecBtn = document.getElementById("font-dec-btn");
  const fontLabel = document.getElementById("font-size-label");
  const wordWrapToggle = document.getElementById("word-wrap-toggle");
  const fullscreenBtn = document.getElementById("fullscreen-toggle-btn");
  const editor = document.getElementById("code-editor");

  settingsBtn.addEventListener("click", () => {
    settingsModal.classList.toggle("hidden");
  });

  closeSettingsBtn.addEventListener("click", () => {
    settingsModal.classList.add("hidden");
  });

  fontIncBtn.addEventListener("click", () => {
    if (currentFontSize < 24) {
      currentFontSize += 2;
      editor.style.fontSize = currentFontSize + "px";
      document.getElementById("line-gutter").style.fontSize = currentFontSize + "px";
      fontLabel.textContent = currentFontSize + "px";
    }
  });

  fontDecBtn.addEventListener("click", () => {
    if (currentFontSize > 10) {
      currentFontSize -= 2;
      editor.style.fontSize = currentFontSize + "px";
      document.getElementById("line-gutter").style.fontSize = currentFontSize + "px";
      fontLabel.textContent = currentFontSize + "px";
    }
  });

  wordWrapToggle.addEventListener("change", (e) => {
    editor.style.whiteSpace = e.target.checked ? "pre-wrap" : "pre";
  });

  fullscreenBtn.addEventListener("click", () => {
    if (!document.fullscreenElement) {
      document.documentElement.requestFullscreen().catch(() => {});
      fullscreenBtn.textContent = "⛶ Exit Fullscreen";
    } else {
      document.exitFullscreen().catch(() => {});
      fullscreenBtn.textContent = "⛶ Fullscreen";
    }
  });
}

function setupLeftTabs() {
  const tabs = [
    { btn: "tab-desc", panel: "panel-view-desc" },
    { btn: "tab-ai-coach", panel: "panel-view-ai-coach" },
    { btn: "tab-submissions", panel: "panel-view-submissions" },
  ];

  tabs.forEach((t) => {
    document.getElementById(t.btn).addEventListener("click", () => {
      tabs.forEach((o) => {
        document.getElementById(o.btn).classList.remove("active");
        document.getElementById(o.panel).classList.add("hidden");
      });
      document.getElementById(t.btn).classList.add("active");
      document.getElementById(t.panel).classList.remove("hidden");
      if (t.btn === "tab-submissions") {
        loadHistory();
      }
    });
  });
}

function setupConsoleTabs() {
  const tabs = [
    { btn: "tab-sample-tests", panel: "console-view-samples" },
    { btn: "tab-custom-input", panel: "console-view-custom" },
    { btn: "tab-results", panel: "console-view-results" },
  ];

  tabs.forEach((t) => {
    document.getElementById(t.btn).addEventListener("click", () => {
      tabs.forEach((o) => {
        document.getElementById(o.btn).classList.remove("active");
        document.getElementById(o.panel).classList.add("hidden");
      });
      document.getElementById(t.btn).classList.add("active");
      document.getElementById(t.panel).classList.remove("hidden");
    });
  });
}

function switchConsoleTab(tabId) {
  document.getElementById(tabId).click();
}

function setupAiButtons() {
  document.getElementById("ai-btn-hint-1").addEventListener("click", () => requestAiAssist("HINT", "AI Hint 1: Invariant"));
  document.getElementById("ai-btn-hint-2").addEventListener("click", () => requestAiAssist("HINT", "AI Hint 2: Data Structure & Approach"));
  document.getElementById("ai-btn-concept").addEventListener("click", () => requestAiAssist("EXPLAIN_CONCEPT", "Algorithmic Concept & Big-O Complexity"));
  document.getElementById("ai-btn-explain").addEventListener("click", () => requestAiAssist("EXPLAIN_CODE", "Code Walkthrough"));
  document.getElementById("ai-btn-debug").addEventListener("click", () => requestAiAssist("DEBUG", "Debugging Analysis"));
  document.getElementById("ai-copy-btn").addEventListener("click", copyAiResponse);
}

function setupEditor() {
  const editor = document.getElementById("code-editor");
  const gutter = document.getElementById("line-gutter");

  function updateLineNumbers() {
    const lines = editor.value.split("\n").length;
    let nums = "";
    for (let i = 1; i <= lines; i++) {
      nums += i + "\n";
    }
    gutter.textContent = nums;
  }

  editor.addEventListener("scroll", () => {
    gutter.scrollTop = editor.scrollTop;
  });

  editor.addEventListener("input", () => {
    updateLineNumbers();
    saveCurrentDraft();
  });

  editor.addEventListener("keydown", (e) => {
    // Ctrl + Enter or Cmd + Enter -> Run Code
    if ((e.ctrlKey || e.metaKey) && e.key === "Enter") {
      e.preventDefault();
      if (e.shiftKey) {
        execute(true);
      } else {
        execute(false);
      }
      return;
    }

    // Tab key -> 4 spaces
    if (e.key === "Tab") {
      e.preventDefault();
      const start = editor.selectionStart;
      const end = editor.selectionEnd;
      const val = editor.value;
      editor.value = val.substring(0, start) + "    " + val.substring(end);
      editor.selectionStart = editor.selectionEnd = start + 4;
      updateLineNumbers();
      saveCurrentDraft();
      return;
    }

    // Auto-indent on Enter
    if (e.key === "Enter") {
      const pos = editor.selectionStart;
      const val = editor.value;
      const lineStart = val.lastIndexOf("\n", pos - 1) + 1;
      const currentLine = val.substring(lineStart, pos);
      const match = currentLine.match(/^(\s+)/);
      if (match) {
        e.preventDefault();
        const indent = match[1];
        editor.value = val.substring(0, pos) + "\n" + indent + val.substring(pos);
        editor.selectionStart = editor.selectionEnd = pos + 1 + indent.length;
        updateLineNumbers();
        saveCurrentDraft();
      }
    }
  });

  updateLineNumbers();
}

function saveCurrentDraft() {
  if (!problem) return;
  const code = document.getElementById("code-editor").value;
  try {
    localStorage.setItem("studentos_draft_problem_" + problem.id, code);
    document.getElementById("draft-status-msg").textContent = "Draft saved locally (" + new Date().toLocaleTimeString() + ")";
  } catch (e) {}
}

function manualSaveDraft() {
  saveCurrentDraft();
  showToast("Draft Saved", "Your solution has been preserved in local browser storage.");
}

async function loadProblem(id) {
  try {
    const res = await api.get(`/api/coding/problems/${id}`);
    problem = res.data;
    languages = problem.languages || [];
    renderProblem();
    loadHistory();
  } catch (err) {
    showError(err.message);
  }
}

function renderProblem() {
  document.title = `${problem.title} | StudentOS-AI`;
  document.getElementById("problem-title").textContent = problem.title;
  document.getElementById("workspace-nav-title").textContent = problem.title;
  document.getElementById("prob-num-indicator").textContent = `#${problem.id} of 10`;

  const diffBadge = document.getElementById("difficulty-badge");
  diffBadge.textContent = problem.difficulty;
  diffBadge.className = `badge ${problem.difficulty.toLowerCase()}`;
  diffBadge.classList.remove("hidden");

  document.getElementById("topic-badge").textContent = problem.topic.replace(/_/g, " ");
  document.getElementById("xp-reward").textContent = `+${problem.xpReward} XP`;
  document.getElementById("problem-meta").textContent =
    `⏱ Time Limit: ${problem.timeLimitMs}ms | 💾 Memory Limit: ${problem.memoryLimitKb}KB | 📊 Total Attempts: ${problem.attempts}`;

  document.getElementById("problem-description").innerHTML = formatStatement(problem.description);

  // Render Examples block
  renderExamples();

  // Render testcase sub-tabs
  setupTestCasesPills();

  if (problem.solved) {
    document.getElementById("solved-flag").classList.remove("hidden");
  }

  // Language selector
  const select = document.getElementById("language-select");
  select.innerHTML = "";
  languages.forEach((lang) => {
    const opt = document.createElement("option");
    opt.value = lang.id;
    opt.textContent = `${lang.displayName} (${lang.version})`;
    select.appendChild(opt);
  });

  if (languages.length > 0) {
    selectedLanguageId = languages[0].id;
    select.value = selectedLanguageId;

    // Check localStorage for saved draft first
    const savedDraft = localStorage.getItem("studentos_draft_problem_" + problem.id);
    if (savedDraft && savedDraft.trim().length > 0) {
      setEditorCode(savedDraft);
      document.getElementById("draft-status-msg").textContent = "Restored saved draft";
    } else {
      setEditorCode(languages[0].starterCode);
    }
  }

  select.addEventListener("change", () => {
    selectedLanguageId = Number(select.value);
    const lang = languages.find((l) => l.id === selectedLanguageId);
    if (lang) {
      setEditorCode(lang.starterCode);
    }
  });
}

function renderExamples() {
  const container = document.getElementById("examples-list");
  container.innerHTML = `
    <div class="example-card">
      <h5 style="color:var(--text); margin-bottom:6px;">Sample Example 1</h5>
      <div class="case-col">
        <label>Input (stdin):</label>
        <pre class="sample-box">${escapeHtml(problem.sampleInput)}</pre>
      </div>
      <div class="case-col" style="margin-top:6px;">
        <label>Expected Output:</label>
        <pre class="sample-box">${escapeHtml(problem.sampleOutput)}</pre>
      </div>
    </div>
  `;
}

function setupTestCasesPills() {
  sampleCases = [
    { id: 0, input: problem.sampleInput, expected: problem.sampleOutput },
  ];

  const pillContainer = document.getElementById("testcase-pills");
  pillContainer.innerHTML = `
    <button class="case-pill-btn active" data-case="0">Case 1 (Sample)</button>
  `;

  document.getElementById("case-view-input").textContent = sampleCases[0].input;
  document.getElementById("case-view-expected").textContent = sampleCases[0].expected;

  pillContainer.querySelectorAll(".case-pill-btn").forEach((btn) => {
    btn.addEventListener("click", () => {
      pillContainer.querySelectorAll(".case-pill-btn").forEach((b) => b.classList.remove("active"));
      btn.classList.add("active");
      const idx = parseInt(btn.getAttribute("data-case"), 10);
      activeCaseIndex = idx;
      document.getElementById("case-view-input").textContent = sampleCases[idx].input;
      document.getElementById("case-view-expected").textContent = sampleCases[idx].expected;
    });
  });
}

function formatStatement(desc) {
  if (!desc) return "";
  return escapeHtml(desc)
    .replace(/\n\n/g, "<br/><br/>")
    .replace(/\n/g, "<br/>");
}

function setEditorCode(code) {
  const editor = document.getElementById("code-editor");
  editor.value = code;
  const lines = code.split("\n").length;
  let nums = "";
  for (let i = 1; i <= lines; i++) {
    nums += i + "\n";
  }
  document.getElementById("line-gutter").textContent = nums;
}

function resetStarterCode() {
  const lang = languages.find((l) => l.id === selectedLanguageId);
  if (lang) {
    if (confirm("Reset editor to original starter code? Any unsaved edits will be cleared.")) {
      localStorage.removeItem("studentos_draft_problem_" + problem.id);
      setEditorCode(lang.starterCode);
      showToast("Code Reset", "Starter code restored for " + lang.displayName);
    }
  }
}

function copyEditorCode() {
  const code = document.getElementById("code-editor").value;
  navigator.clipboard.writeText(code).then(() => {
    showToast("Copied", "Source code copied to clipboard.");
  });
}

async function execute(isSubmit, useCustom = false) {
  const btnEl = isSubmit ? document.getElementById("submit-btn") : document.getElementById("run-btn");
  btnEl.disabled = true;
  const oldText = btnEl.textContent;
  btnEl.textContent = isSubmit ? "🚀 Judging..." : "▶ Executing...";

  const sourceCode = document.getElementById("code-editor").value;
  const customInput = useCustom ? document.getElementById("custom-test-input").value : null;
  const payload = { languageId: selectedLanguageId, sourceCode, customInput };

  try {
    const path = isSubmit
      ? `/api/coding/problems/${problem.id}/submit`
      : `/api/coding/problems/${problem.id}/run`;

    const res = await api.post(path, payload);
    const data = res.data;
    lastExecutionResult = data;

    switchConsoleTab("tab-results");

    if (isSubmit) {
      renderSubmitResult(data);
      loadHistory();
      if (data.solved && data.xpEarned > 0) {
        showToast("Problem Solved! +" + data.xpEarned + " XP",
          data.achievementsUnlocked && data.achievementsUnlocked.length
            ? "🏆 Unlocked: " + data.achievementsUnlocked.map((a) => a.title).join(", ")
            : "🔥 Day streak updated!");
        document.getElementById("solved-flag").classList.remove("hidden");
      }
    } else {
      renderRunResult(data, useCustom);
    }
  } catch (err) {
    switchConsoleTab("tab-results");
    showExecutionError(err.message);
  } finally {
    btnEl.disabled = false;
    btnEl.textContent = oldText;
  }
}

function renderRunResult(data, isCustom) {
  const title = document.getElementById("result-title");
  const stats = document.getElementById("result-stats");
  const cases = document.getElementById("result-cases");

  if (data.accepted) {
    title.textContent = "✔ " + data.message;
    title.style.color = "var(--green)";
  } else {
    title.textContent = "✘ " + data.message;
    title.style.color = "var(--red)";
  }

  stats.innerHTML = `<span class="badge" style="background: var(--chip-bg);">${isCustom ? "Custom Testcase" : "Sample Tests"}</span>`;

  cases.innerHTML = (data.cases || []).map((c, i) => `
    <div class="case-card ${c.passed ? "pass" : "fail"}">
      <div class="case-header">
        <span>${isCustom ? "Custom Testcase" : "Sample Test #" + (i + 1)}</span>
        <span class="case-status-badge ${c.passed ? "ok" : "bad"}">${c.passed ? "PASSED" : c.status}</span>
      </div>
      <div class="case-grid">
        <div class="case-col">
          <label>Input (stdin):</label>
          <pre>${escapeHtml(c.input || "(empty)")}</pre>
        </div>
        ${c.expectedOutput ? `
        <div class="case-col">
          <label>Expected Output:</label>
          <pre>${escapeHtml(c.expectedOutput)}</pre>
        </div>` : ""}
        <div class="case-col">
          <label>Actual Output (stdout):</label>
          <pre>${escapeHtml(c.actualOutput ?? c.error ?? "(no output)")}</pre>
        </div>
      </div>
    </div>`).join("");
}

function renderSubmitResult(data) {
  const title = document.getElementById("result-title");
  const stats = document.getElementById("result-stats");
  const cases = document.getElementById("result-cases");
  const ok = data.status === "ACCEPTED";

  title.textContent = `${ok ? "✔ ACCEPTED" : "✘ " + data.status.replace(/_/g, " ")}`;
  title.style.color = ok ? "var(--green)" : "var(--red)";

  stats.innerHTML = `
    <span class="badge ${ok ? "easy" : "hard"}">${data.testCasesPassed}/${data.testCasesTotal} Tests Passed (${data.score}%)</span>
    ${data.xpEarned > 0 ? `<span class="xp-chip">+${data.xpEarned} XP</span>` : ""}
    ${data.streak > 0 ? `<span class="badge" style="background: rgba(251, 191, 36, 0.2); color: var(--amber);">🔥 ${data.streak} Day Streak</span>` : ""}
  `;

  cases.innerHTML = `
    <div class="case-card ${ok ? "pass" : "fail"}">
      <div class="case-header">
        <span>Judge Verdict</span>
        <span class="case-status-badge ${ok ? "ok" : "bad"}">${data.status}</span>
      </div>
      <div style="padding: 14px; font-size: 13.5px; color: var(--text);">
        ${escapeHtml(data.message)}
      </div>
    </div>
  `;
}

function showExecutionError(errMsg) {
  const title = document.getElementById("result-title");
  const stats = document.getElementById("result-stats");
  const cases = document.getElementById("result-cases");

  title.textContent = "✘ Execution Error";
  title.style.color = "var(--red)";
  stats.innerHTML = "";
  cases.innerHTML = `<div class="case-card fail"><div style="padding: 14px; color: var(--red); font-size: 13.5px;">${escapeHtml(errMsg)}</div></div>`;
}

async function requestAiAssist(action, label) {
  const box = document.getElementById("ai-response-box");
  const badge = document.getElementById("ai-response-type-badge");
  const content = document.getElementById("ai-response-content");

  badge.textContent = label;
  content.innerHTML = `<div class="spinner" style="width:20px;height:20px;margin-bottom:8px;"></div><p class="muted">AI Coding Tutor is analyzing your problem & code...</p>`;
  box.classList.remove("hidden");

  const sourceCode = document.getElementById("code-editor").value;
  let errorOutput = "";
  if (lastExecutionResult) {
    errorOutput = JSON.stringify(lastExecutionResult);
  }

  try {
    const res = await api.post(`/api/coding/problems/${problem.id}/ai-assist`, {
      action,
      languageId: selectedLanguageId,
      sourceCode,
      errorOutput
    });

    const responseText = res.data.response || "No response received.";
    content.innerHTML = renderMarkdown(responseText);
  } catch (err) {
    content.innerHTML = `<p style="color: var(--red);">AI Assistant is currently busy: ${escapeHtml(err.message)}</p>`;
  }
}

function copyAiResponse() {
  const text = document.getElementById("ai-response-content").innerText;
  navigator.clipboard.writeText(text).then(() => {
    showToast("Copied", "AI explanation copied.");
  });
}

function renderMarkdown(md) {
  if (!md) return "";
  let html = escapeHtml(md);

  // Headers
  html = html.replace(/^### (.*$)/gim, '<h4 style="color:var(--accent);margin:12px 0 6px;">$1</h4>');
  html = html.replace(/^## (.*$)/gim, '<h3 style="color:var(--accent);margin:14px 0 8px;">$1</h3>');
  html = html.replace(/^# (.*$)/gim, '<h2 style="color:var(--accent);margin:16px 0 10px;">$1</h2>');

  // Bold & Italic
  html = html.replace(/\*\*(.*?)\*\*/g, '<strong>$1</strong>');
  html = html.replace(/\*(.*?)\*/g, '<em>$1</em>');

  // Inline Code
  html = html.replace(/`([^`]+)`/g, '<code style="background:rgba(56,189,248,0.15);padding:2px 6px;border-radius:4px;color:var(--accent);">$1</code>');

  // Bullet Lists
  html = html.replace(/^\* (.*$)/gim, '<li style="margin-left:20px;margin-bottom:4px;">$1</li>');
  html = html.replace(/^- (.*$)/gim, '<li style="margin-left:20px;margin-bottom:4px;">$1</li>');

  // Line breaks
  html = html.replace(/\n\n/g, '<br/><br/>').replace(/\n/g, '<br/>');

  return html;
}

async function loadHistory() {
  const body = document.getElementById("history-body");
  body.innerHTML = '<tr><td colspan="6" style="color: var(--muted); text-align: center; padding: 16px;">Loading submissions...</td></tr>';
  try {
    const res = await api.get(`/api/coding/submissions?problemId=${problem.id}&page=1&size=10`);
    const items = res.data.items || [];
    if (items.length === 0) {
      body.innerHTML = '<tr><td colspan="6" style="color: var(--muted); text-align: center; padding: 16px;">No submissions yet. Submit your code to track progress!</td></tr>';
      return;
    }
    body.innerHTML = items.map((s) => {
      const ok = s.status === "ACCEPTED";
      const mid = s.status === "SOLVED" || s.status === "ATTEMPTED";
      return `
        <tr>
          <td>#${s.id}</td>
          <td><span class="status-chip ${ok ? "ok" : mid ? "mid" : "bad"}">${s.status.replace(/_/g, " ")}</span></td>
          <td>${s.testCasesPassed ?? "-"}/${s.testCasesTotal ?? "-"}</td>
          <td>${s.executionTimeMs != null ? s.executionTimeMs + "ms" : "-"}</td>
          <td>${s.score ?? "-"}%</td>
          <td>${new Date(s.createdAt).toLocaleDateString()}</td>
        </tr>`;
    }).join("");
  } catch (err) {
    body.innerHTML = `<tr><td colspan="6" style="color: var(--red);">${escapeHtml(err.message)}</td></tr>`;
  }
}

function showToast(title, message) {
  const toast = document.getElementById("toast");
  document.getElementById("toast-title").textContent = title;
  document.getElementById("toast-message").textContent = message;
  toast.classList.remove("hidden");
  setTimeout(() => toast.classList.add("hidden"), 5000);
}

function showError(message) {
  document.getElementById("problem-title").textContent = "Problem Unavailable";
  document.getElementById("problem-description").textContent = message;
  document.getElementById("run-btn").disabled = true;
  document.getElementById("submit-btn").disabled = true;
}

function escapeHtml(s) {
  return String(s ?? "").replace(/[&<>"']/g, (c) => ({
    "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;",
  }[c]));
}
