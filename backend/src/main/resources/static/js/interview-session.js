if (!auth.requireAuthentication()) {
  // redirected to login
} else {
  initSession();
}

let currentNumber = 1;
let totalQuestions = 10;
let interviewId = null;
let feedbackData = null;

function initSession() {
  document.getElementById("logout-btn").addEventListener("click", () => auth.logout());
  interviewId = sessionStorage.getItem("interview_id");
  totalQuestions = parseInt(sessionStorage.getItem("interview_total") || "10", 10);
  if (!interviewId) {
    showError("No active interview. Start one from the interviews page.");
    return;
  }
  document.getElementById("session-title").textContent = sessionStorage.getItem("interview_title") || "Interview";

  document.getElementById("answer-form").addEventListener("submit", submitAnswer);
  document.getElementById("next-btn").addEventListener("click", nextQuestion);
  document.getElementById("finish-btn").addEventListener("click", finishInterview);
  document.getElementById("abandon-btn").addEventListener("click", abandonInterview);
  document.getElementById("answer-input").addEventListener("input", () => {
    const el = document.getElementById("answer-input");
    document.getElementById("answer-count").textContent = `${el.value.length} / 20000`;
  });

  loadQuestion(1);
}

function showError(message) {
  document.getElementById("question-card").innerHTML =
    `<p class="muted">${escapeHtml(message)}</p>`;
}

async function loadQuestion(number) {
  currentNumber = number;
  document.getElementById("question-card").classList.remove("hidden");
  document.getElementById("feedback-card").classList.add("hidden");
  document.getElementById("answer-form").reset();
  document.getElementById("answer-count").textContent = "0 / 20000";
  document.getElementById("session-count").textContent = `${number} / ${totalQuestions}`;
  document.getElementById("progress-fill").style.width = `${(number / totalQuestions) * 100}%`;

  try {
    const q = (await api.get(`/api/interviews/${interviewId}/current-question?questionNumber=${number}`)).data;
    if (!q) {
      finishInterview();
      return;
    }
    document.getElementById("q-text").textContent = q.question;
    document.getElementById("q-type").textContent = q.type;
    document.getElementById("q-difficulty").textContent = q.difficulty;
    const topic = document.getElementById("q-topic");
    topic.textContent = q.topic || "";
    topic.style.display = q.topic ? "" : "none";
    document.getElementById("session-meta").textContent =
      `${q.type} · ${q.difficulty}${q.topic ? " · " + q.topic : ""}`;
  } catch (error) {
    showError(error.message);
  }
}

async function submitAnswer(e) {
  e.preventDefault();
  const text = document.getElementById("answer-input").value.trim();
  if (!text) return;
  const btn = document.getElementById("submit-btn");
  btn.disabled = true;
  btn.textContent = "Evaluating...";

  try {
    const data = (await api.post(
      `/api/interviews/${interviewId}/questions/${currentNumber}/answers`,
      { answerText: text, answerSource: "TEXT" }
    )).data;
    feedbackData = data;
    renderFeedback(data);
  } catch (error) {
    showError(error.message);
  } finally {
    btn.disabled = false;
    btn.textContent = "Submit answer";
  }
}

function renderFeedback(data) {
  const f = data.feedback || {};
  document.getElementById("question-card").classList.add("hidden");
  document.getElementById("feedback-card").classList.remove("hidden");

  const dims = [
    ["Technical", f.technicalScore],
    ["Communication", f.communicationScore],
    ["Relevance", f.relevanceScore],
    ["Clarity", f.clarityScore],
    ["Confidence", f.confidenceScore],
    ["Structure", f.structureScore],
  ]
    .filter(([, v]) => v != null)
    .map(([label, value]) =>
      `<div class="stat-cell"><span class="stat-value">${value}</span><span class="stat-label">${label}</span></div>`)
    .join("");

  document.getElementById("feedback-body").innerHTML = `
    <div class="feedback-top">
      <div class="overall-ring">${f.overallScore}<small>/100</small></div>
      <div class="stats-grid small">${dims}</div>
    </div>
    ${f.feedback ? `<div class="feedback-text">${escapeHtml(f.feedback)}</div>` : ""}
    ${listBlock("Strengths", f.strengths, "ok")}
    ${listBlock("Weaknesses", f.weaknesses, "warn")}
    ${listBlock("Improvement suggestions", f.improvementSuggestions, "info")}
  `;

  document.getElementById("next-btn").classList.toggle("hidden", currentNumber >= totalQuestions);
  document.getElementById("finish-btn").classList.toggle("hidden", currentNumber < totalQuestions);
}

function listBlock(title, items, tone) {
  if (!items || items.length === 0) return "";
  const lis = items.map((i) => `<li>${escapeHtml(i)}</li>`).join("");
  return `<div class="feedback-list ${tone}"><h4>${title}</h4><ul>${lis}</ul></div>`;
}

function nextQuestion() {
  loadQuestion(currentNumber + 1);
}

async function finishInterview() {
  try {
    const data = (await api.request(`/api/interviews/${interviewId}/finish`, { method: "PUT" })).data;
    sessionStorage.removeItem("interview_id");
    window.location.href = `/interview-results.html?id=${data.interviewId}`;
  } catch (error) {
    showError(error.message);
  }
}

async function abandonInterview() {
  if (!confirm("End this interview? Answers so far will be discarded.")) return;
  try {
    await api.request(`/api/interviews/${interviewId}/abandon`, { method: "PUT" });
  } catch {
    // ignore - still navigate away
  }
  sessionStorage.removeItem("interview_id");
  window.location.href = "/interview.html";
}

function escapeHtml(value) {
  return String(value == null ? "" : value)
    .replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;").replace(/'/g, "&#39;");
}
