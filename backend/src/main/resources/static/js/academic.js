let dashboard = null;

function initAcademic() {
  document.getElementById("logout-btn").addEventListener("click", () => auth.logout());
  document.getElementById("refresh-btn").addEventListener("click", loadAcademic);
  document.getElementById("semester-form").addEventListener("submit", createSemester);
  document.getElementById("subject-form").addEventListener("submit", createSubject);
  document.getElementById("record-form").addEventListener("submit", saveRecord);
  document.getElementById("record-type").addEventListener("change", renderRecordFields);
  document.getElementById("ask-ai-btn").addEventListener("click", askAcademicAi);
  document.getElementById("preview-import-btn").addEventListener("click", previewImport);
  document.querySelectorAll("[data-open]").forEach((b) => b.addEventListener("click", () => {
    document.getElementById(b.dataset.open).classList.toggle("hidden");
  }));
  renderRecordFields();
  loadAcademic();
}

async function loadAcademic() {
  try {
    const res = await api.get("/api/academic/dashboard");
    dashboard = res.data;
    renderDashboard();
  } catch (err) {
    showToast(err.message);
  }
}

function renderDashboard() {
  const sem = dashboard.semester;
  document.getElementById("semester-title").textContent = sem ? sem.name : "Academic Performance";
  document.getElementById("semester-subtitle").textContent = sem ? `${sem.academicYear} · ${sem.status}` : "Set up your current semester.";
  document.getElementById("empty-state").classList.toggle("hidden", !dashboard.emptyStates?.length);
  document.getElementById("empty-message").textContent = (dashboard.emptyStates || []).join(" ");
  const a = dashboard.analytics || {};
  setText("metric-performance", a.overallPerformance == null ? "--" : `${a.overallPerformance}%`);
  setText("metric-state", a.state || "INSUFFICIENT_DATA");
  setText("metric-gpa", a.gpa == null ? "--" : a.gpa);
  setText("metric-assignments", dashboard.assignments?.filter((x) => x.status !== "COMPLETED").length || 0);
  setText("metric-exams", dashboard.exams?.length || 0);
  setText("metric-workload", a.workloadStatus || "LOW");
  setText("metric-workload-rule", a.workloadFormula || "This week");
  renderSubjects();
  renderRisks();
  renderDeadlines();
  renderRecommendations();
  syncSubjectOptions();
}

function renderSubjects() {
  const list = document.getElementById("subject-list");
  const subjects = dashboard.subjects || [];
  if (!subjects.length) {
    list.innerHTML = '<div class="item">Add your subjects.</div>';
    return;
  }
  list.innerHTML = subjects.map((s) => `
    <article class="subject-card">
      <h3>${esc(s.name)}</h3>
      <p class="muted">${esc(s.code)} · ${s.credits || 0} credits</p>
      ${metricBar("Attendance", s.attendancePercent, s.attendanceStatus)}
      ${metricBar("Performance", s.performancePercent, s.performanceState)}
      ${metricBar("Syllabus", s.syllabusPercent, "topics")}
      <div class="pill-row">
        <span class="pill">${esc(s.risk || "Stable")}</span>
        ${s.grade ? `<span class="pill">Grade ${esc(s.grade)}</span>` : ""}
      </div>
      <button class="nav-btn" onclick="openSubject(${s.id})">Details</button>
    </article>`).join("");
}

function metricBar(label, value, note) {
  const pct = value == null ? 0 : Number(value);
  const cls = pct >= 75 ? "good" : pct >= 50 ? "warn" : "bad";
  return `<div class="mini"><span>${label}: ${value == null ? "--" : `${pct}%`} ${note ? `· ${esc(note)}` : ""}</span><div class="bar"><div class="fill ${cls}" style="width:${Math.min(100, pct)}%"></div></div></div>`;
}

async function openSubject(id) {
  try {
    const res = await api.get(`/api/academic/subjects/${id}`);
    const d = res.data;
    document.getElementById("ai-answer").textContent = `${d.subject.name}\nAttendance: ${d.attendance.percent ?? "--"}%\nAssessments: ${d.assessments.length}\nAssignments: ${d.assignments.length}\nExams: ${d.exams.length}\nTopics: ${d.topics.length}\n\n${d.insights.join("\\n")}`;
  } catch (err) {
    showToast(err.message);
  }
}

function renderRisks() {
  const list = document.getElementById("risk-list");
  const risks = dashboard.risks || [];
  list.innerHTML = risks.length ? risks.map((r) => `<div class="item risk ${esc(r.severity)}"><strong>${esc(r.title)}</strong><p>${esc(r.detail)}</p></div>`).join("") : '<div class="item">No academic risks from current records.</div>';
}

function renderDeadlines() {
  const list = document.getElementById("deadline-list");
  const assignments = (dashboard.assignments || []).map((a) => `<div class="item"><strong>${esc(a.title)}</strong><p>${esc(a.deadlineLabel)} · ${esc(a.status)} · ${esc(a.priority)}</p></div>`);
  const exams = (dashboard.exams || []).map((e) => `<div class="item"><strong>${esc(e.name)}</strong><p>${esc(e.type)} · ${esc(e.countdown)}</p></div>`);
  list.innerHTML = assignments.concat(exams).join("") || '<div class="item">No deadlines recorded.</div>';
}

function renderRecommendations() {
  const list = document.getElementById("recommendation-list");
  const recs = dashboard.recommendations || [];
  list.innerHTML = recs.length ? recs.map((r) => `
    <div class="item">
      <strong>${esc(r.subject)}${r.topic ? ` · ${esc(r.topic)}` : ""}</strong>
      <p>${esc(r.reason)}</p>
      <button class="nav-btn" onclick="acceptRecommendation('${esc(r.id)}')">Accept</button>
      <button class="nav-btn" onclick="rejectRecommendation('${esc(r.id)}')">Reject</button>
    </div>`).join("") : '<div class="item">No recommendation yet. Add attendance, marks, topics, assignments or exams.</div>';
}

async function createSemester(event) {
  event.preventDefault();
  const body = {
    name: val("semester-name"),
    academicYear: val("academic-year"),
    startDate: val("semester-start") || null,
    endDate: val("semester-end") || null,
    attendanceThreshold: num("attendance-threshold"),
    status: "ACTIVE"
  };
  await api.post("/api/academic/semesters", body);
  showToast("Semester created");
  event.target.reset();
  loadAcademic();
}

async function createSubject(event) {
  event.preventDefault();
  if (!dashboard.semester) return showToast("Create a semester first");
  const body = {
    semesterId: dashboard.semester.id,
    code: val("subject-code"),
    name: val("subject-name"),
    credits: num("subject-credits") || 0,
    grade: val("subject-grade") || null,
    gradePoint: num("subject-grade-point")
  };
  await api.post("/api/academic/subjects", body);
  showToast("Subject added");
  event.target.reset();
  loadAcademic();
}

function renderRecordFields() {
  const type = val("record-type");
  const fields = {
    attendance: '<input id="held" aria-label="Classes held" type="number" min="0" placeholder="Classes held" required /><input id="attended" aria-label="Classes attended" type="number" min="0" placeholder="Classes attended" required /><input id="upcoming" aria-label="Upcoming classes" type="number" min="0" placeholder="Upcoming classes" />',
    assessment: '<input id="assessment-name" aria-label="Assessment name" placeholder="Quiz 1" required /><input id="max-marks" aria-label="Max marks" type="number" min="0.01" step="0.01" placeholder="Max marks" required /><input id="obtained-marks" aria-label="Obtained marks" type="number" min="0" step="0.01" placeholder="Obtained marks" required /><input id="weight" aria-label="Weight" type="number" min="0" max="100" step="0.01" placeholder="Weight optional" />',
    assignment: '<input id="assignment-title" aria-label="Assignment title" placeholder="Complete Mathematics Assignment" required /><input id="assignment-deadline" aria-label="Assignment deadline" type="date" /><select id="assignment-priority" aria-label="Assignment priority"><option>LOW</option><option selected>MEDIUM</option><option>HIGH</option><option>CRITICAL</option></select><input id="assignment-minutes" aria-label="Estimated minutes" type="number" min="5" max="600" placeholder="Estimated minutes" />',
    exam: '<input id="exam-name" aria-label="Exam name" placeholder="Midterm" required /><input id="exam-date" aria-label="Exam date" type="date" /><select id="exam-type" aria-label="Exam type"><option>MIDTERM</option><option>END_SEMESTER</option><option>QUIZ</option><option>LAB</option><option>PRACTICAL</option><option>VIVA</option><option>OTHER</option></select>',
    topic: '<input id="topic-unit" aria-label="Unit name" placeholder="Unit 1" /><input id="topic-title" aria-label="Topic title" placeholder="Variance" required /><select id="topic-status" aria-label="Topic status"><option>NOT_STARTED</option><option>LEARNING</option><option>PRACTICING</option><option>MASTERED</option></select>'
  };
  document.getElementById("record-fields").innerHTML = fields[type];
}

async function saveRecord(event) {
  event.preventDefault();
  const subjectId = Number(val("record-subject"));
  if (!subjectId) return showToast("Add or select a subject");
  const type = val("record-type");
  const endpoints = {
    attendance: ["/api/academic/attendance", { subjectId, classesHeld: num("held"), classesAttended: num("attended"), upcomingClasses: num("upcoming") }],
    assessment: ["/api/academic/assessments", { subjectId, name: val("assessment-name"), maxMarks: num("max-marks"), obtainedMarks: num("obtained-marks"), weight: num("weight") }],
    assignment: ["/api/academic/assignments", { subjectId, title: val("assignment-title"), deadline: val("assignment-deadline") || null, priority: val("assignment-priority"), estimatedMinutes: num("assignment-minutes") }],
    exam: ["/api/academic/exams", { subjectId, name: val("exam-name"), date: val("exam-date") || null, type: val("exam-type") }],
    topic: ["/api/academic/topics", { subjectId, unitName: val("topic-unit"), title: val("topic-title"), status: val("topic-status") }]
  };
  const [url, body] = endpoints[type];
  await api.post(url, body);
  showToast("Record saved");
  event.target.reset();
  renderRecordFields();
  loadAcademic();
}

async function askAcademicAi() {
  const question = val("ai-question");
  if (!question) return;
  const res = await api.post("/api/academic/ai/analyze", { question });
  document.getElementById("ai-answer").textContent = res.data.answer;
}

async function acceptRecommendation(id) {
  await api.post("/api/academic/ai/study-plan/accept", { recommendationId: id });
  showToast("Study task scheduled");
}

function rejectRecommendation(id) {
  showToast(`Recommendation ${id} rejected for now`);
}

async function previewImport() {
  try {
    const body = JSON.parse(document.getElementById("import-json").value || "{}");
    const res = await api.post("/api/academic/import/preview", body);
    document.getElementById("import-result").textContent = JSON.stringify(res.data, null, 2);
  } catch (err) {
    showToast(err.message);
  }
}

function syncSubjectOptions() {
  const select = document.getElementById("record-subject");
  select.innerHTML = (dashboard.subjects || []).map((s) => `<option value="${s.id}">${esc(s.code)} · ${esc(s.name)}</option>`).join("");
}
function val(id) { return document.getElementById(id)?.value?.trim() || ""; }
function num(id) { const value = val(id); return value === "" ? null : Number(value); }
function setText(id, text) { document.getElementById(id).textContent = text; }
function showToast(message) {
  const toast = document.getElementById("toast");
  toast.textContent = message;
  toast.classList.remove("hidden");
  clearTimeout(showToast._t);
  showToast._t = setTimeout(() => toast.classList.add("hidden"), 3500);
}
function esc(value) {
  return String(value ?? "").replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
}

if (!auth.requireAuthentication()) {
  // redirected
} else {
  initAcademic();
}
