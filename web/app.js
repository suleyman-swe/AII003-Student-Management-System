"use strict";

const $ = selector => document.querySelector(selector);
const tracks = { GENERAL: "General", RESEARCH: "Research", INTERNSHIP: "Internship" };
const nextStatuses = {
  SUBMITTED: ["INTERVIEW", "OFFER", "REJECTED"],
  INTERVIEW: ["OFFER", "REJECTED"],
  OFFER: [], REJECTED: []
};
let students = [], mentors = [], jobs = [];
let selectedId = null;
let editingId = null;
let pendingAction = null;
let toastTimer;

const current = () => students.find(s => s.studentId === selectedId);
const icon = name => `<svg class="icon" aria-hidden="true"><use href="#ico-${name}"/></svg>`;
const lower = text => text.toLowerCase();
const esc = value => String(value).replaceAll("&", "&amp;").replaceAll("<", "&lt;")
  .replaceAll(">", "&gt;").replaceAll('"', "&quot;").replaceAll("'", "&#39;");
const shortDate = iso => new Date(iso + "T12:00:00").toLocaleDateString("en-GB",
  {day: "numeric", month: "short", year: "numeric"});
const option = (value, label) => `<option value="${esc(value)}">${esc(label)}</option>`;
const titleCase = code => code[0] + lower(code.slice(1));

function notify(message) {
  clearTimeout(toastTimer);
  $("#toast").textContent = message;
  $("#toast").hidden = false;
  toastTimer = setTimeout(() => { $("#toast").hidden = true; }, 3200);
}

// The Java server owns all data. No records are saved in the browser.
async function api(path, method = "GET", data) {
  const options = {method};
  if (data !== undefined) {
    options.headers = {"Content-Type": "application/json"};
    options.body = JSON.stringify(data);
  }
  let response;
  try {
    response = await fetch("/api/" + path, options);
  } catch {
    $("#connection").className = "offline";
    $("#connection").textContent = "API offline";
    throw new Error("Cannot reach StudentPath. Start the Java server and try again.");
  }
  $("#connection").className = "online";
  $("#connection").textContent = "API online";
  if (response.status === 204) return null;
  const result = await response.json();
  if (!response.ok) throw new Error(result.error || "The request failed.");
  return result;
}

async function load() {
  $("#problem").hidden = true;
  try {
    [students, mentors, jobs] = await Promise.all([api("students"), api("mentors"), api("opportunities")]);
    $("#add").disabled = false;
    $("#mentor").innerHTML = option("", "No mentor") + mentors.map(m => option(m.name, m.name)).join("");
    if (!current()) selectedId = students[0]?.studentId;
    render();
  } catch (error) {
    $("#problem-text").textContent = error.message;
    $("#problem").hidden = false;
    $("#roster").innerHTML = "";
  }
}

function avatar(student) {
  const words = student.name.split(/\s+/);
  const first = Array.from(words[0])[0] || "";
  const last = words.length > 1 ? Array.from(words.at(-1))[0] : "";
  const color = (student.studentId.charCodeAt(student.studentId.length - 1) + 6) % 7;
  return `<span class="avatar c${color}" aria-hidden="true">${esc((first + last).toUpperCase())}</span>`;
}

function badge(student) {
  return `<span class="badge ${lower(student.type)}">${tracks[student.type]}</span>`;
}

function filtered() {
  const query = lower($("#search").value.trim());
  const track = $("#filter").value;
  return students.filter(s => (!track || s.type === track) &&
    lower(s.name + " " + s.studentId).includes(query));
}

function clearFilters() {
  $("#search").value = "";
  $("#filter").value = "";
}

function renderStudents() {
  const visible = filtered();
  if (!visible.some(s => s.studentId === selectedId)) selectedId = visible[0]?.studentId;
  $("#count").textContent = visible.length;
  $("#roster").innerHTML = visible.map(s => `
    <button class="student" data-id="${esc(s.studentId)}" aria-pressed="${s.studentId === selectedId}">
      ${avatar(s)}
      <span class="student-label"><strong>${esc(s.name)}</strong><small>${esc(s.studentId)}</small></span>
      ${badge(s)}
    </button>`).join("") || `<div class="empty">${students.length
      ? 'No matching students.<br><button class="text" id="clear">Clear filters</button>'
      : "No students yet."}</div>`;
  if ($("#clear")) $("#clear").onclick = () => { clearFilters(); renderStudents(); };
  renderProfile();
}

function renderProfile() {
  const s = current();
  $("#applications").hidden = !s;
  if (!s) {
    $("#profile").innerHTML = `<div class="campus"></div><p class="empty">${students.length
      ? "Change your search to find a student." : "Add your first student to create a profile."}</p>`;
    $("#students-view").classList.remove("show-profile");
    return;
  }
  const focus = s.type === "RESEARCH" ? ["Research interest", s.researchInterest]
    : s.type === "INTERNSHIP" ? ["Visa sponsorship", s.needsVisaSponsorship ? "Required" : "Not required"]
    : ["Track", "General studies"];
  $("#profile").innerHTML = `
    <div class="campus"></div>
    <div class="profile-body">
      <div class="profile-top">
        ${avatar(s)}
        <div class="profile-actions">
          <button class="secondary" id="edit">${icon("edit")} Edit profile</button>
          <button class="secondary square" id="delete" aria-label="Delete student" title="Delete student">${icon("trash")}</button>
        </div>
      </div>
      <div class="identity"><h2>${esc(s.name)}</h2>${badge(s)}</div>
      <div class="student-id">Student ID <span>·</span> ${esc(s.studentId)}</div>
      <dl>
        <div><dt>${icon("cap")} GPA</dt><dd>${s.gpa.toFixed(2)} <span>/ 4.00</span></dd></div>
        <div><dt>${icon("target")} ${focus[0]}</dt><dd>${esc(focus[1])}</dd></div>
        <div><dt>${icon("mentor")} Mentor</dt><dd title="${esc(s.mentor?.department || "")}">${esc(s.mentor?.name || "Unassigned")}</dd></div>
      </dl>
      <div class="skills"><span>Skills</span>${s.skills.map(skill => `<span class="skill">${esc(skill)}</span>`).join("")
        || "<small>No skills added</small>"}</div>
    </div>`;
  $("#edit").onclick = () => showEditor(s);
  $("#delete").onclick = () => removeStudent(s);
  renderApplications(s);
}

function organization(job) {
  const marks = {"INT-01": "✦", "INT-02": "≈", "INT-03": "◎", "INT-04": "◩", "INT-05": "◇"};
  return `<div class="job"><span class="mark mark-${esc(job.code)}" aria-hidden="true">${marks[job.code] || "•"}</span>
    <span><strong>${esc(job.title)}</strong><small>${esc(job.organization)}</small></span></div>`;
}

function statusControl(application) {
  const status = application.status;
  const choices = nextStatuses[status];
  if (!choices.length) return `<span class="status ${lower(status)}">${titleCase(status)}</span>`;
  return `<label class="status ${lower(status)}">
    <select data-code="${esc(application.code)}" aria-label="Status for ${esc(application.title)}">
      ${[status, ...choices].map(code => option(code, titleCase(code))).join("")}
    </select>${icon("down")}</label>`;
}

function renderApplications(s) {
  $("#applications").innerHTML = `
    <div class="section-heading">
      <h2>Applications <span class="count">${s.applications.length}</span></h2>
      <button id="apply" class="text">${icon("plus")}Add application</button>
    </div>` + (s.applications.length ? s.applications.map(a => `
      <div class="application">
        ${organization(a)}
        <time datetime="${a.submittedOn}" title="Submitted on">${shortDate(a.submittedOn)}</time>
        ${statusControl(a)}
      </div>`).join("") : '<p class="empty">No applications yet.</p>');
  $("#apply").onclick = () => openApplication(s);
}

function renderJobs() {
  const s = current();
  $("#applicant").innerHTML = students.map(a => option(a.studentId, a.name + " · " + a.studentId)).join("");
  $("#applicant").disabled = !s;
  if (s) $("#applicant").value = s.studentId;
  $("#opportunities").innerHTML = jobs.map(job => {
    const applied = s?.applications.some(a => a.code === job.code);
    const label = applied ? "Applied" : job.closed ? "Closed" : "Apply";
    return `<div class="position">
      ${organization(job)}
      <div class="requirements">GPA ≥ ${job.minimumGpa.toFixed(2)}<small>${job.visaSponsorship ? "Visa support" : "No visa support"}</small></div>
      <div class="deadline">${shortDate(job.deadline)}<small>Deadline</small></div>
      <button class="secondary" data-job="${esc(job.code)}" ${!s || applied || job.closed ? "disabled" : ""}>${label}</button>
    </div>`;
  }).join("") + (s ? "" : '<p class="empty">Add a student before applying.</p>');
}

function render() {
  const jobsOpen = location.hash === "#opportunities";
  document.title = "StudentPath · " + (jobsOpen ? "Opportunities" : "Students");
  $("#students-view").hidden = jobsOpen;
  $("#opportunities-view").hidden = !jobsOpen;
  $(jobsOpen ? "#opportunities-tab" : "#students-tab").setAttribute("aria-current", "page");
  $(jobsOpen ? "#students-tab" : "#opportunities-tab").removeAttribute("aria-current");
  if (jobsOpen) {
    if (!current()) selectedId = students[0]?.studentId;
    renderJobs();
  } else renderStudents();
}

$("#roster").onclick = event => {
  const row = event.target.closest("[data-id]");
  if (!row) return;
  selectedId = row.dataset.id;
  for (const button of document.querySelectorAll(".student")) {
    button.setAttribute("aria-pressed", button === row);
  }
  renderProfile();
  $("#students-view").classList.add("show-profile");
  if (matchMedia("(max-width: 760px)").matches) {
    window.scrollTo(0, 0);
    $("#back-button").focus();
  }
};
$("#back-button").onclick = () => {
  $("#students-view").classList.remove("show-profile");
  $('.student[aria-pressed="true"]')?.focus();
};
$("#search").oninput = renderStudents;
$("#filter").onchange = renderStudents;
$("#applicant").onchange = event => {
  clearFilters();
  selectedId = event.target.value;
  renderJobs();
};
$("#opportunities").onclick = event => {
  const button = event.target.closest("[data-job]");
  if (button) openApplication(current(), button.dataset.job);
};
$("#applications").onchange = async event => {
  const select = event.target;
  const s = current();
  const app = s.applications.find(a => a.code === select.dataset.code);
  if (!app) return;
  select.disabled = true;
  try {
    const updated = await api(`students/${s.studentId}/applications/${app.code}`, "PUT", {status: select.value});
    app.status = updated.status;
    notify("Application status updated.");
  } catch (error) {
    notify(error.message);
  } finally {
    if (s === current()) renderApplications(s);
  }
};
window.addEventListener("hashchange", render);
$("#retry").onclick = load;
// Shared dialog controls keep validation errors next to the form being edited.
for (const button of document.querySelectorAll(".close")) {
  button.onclick = () => button.closest("dialog").close();
}

function showDialog(selector) {
  const dialog = $(selector);
  dialog.querySelector(".form-error").textContent = "";
  dialog.showModal();
}

async function submit(form, action) {
  const errorText = form.querySelector(".form-error");
  const submitButton = form.querySelector('button[type="submit"]');
  submitButton.disabled = true;
  errorText.textContent = "";
  try {
    await action();
    form.closest("dialog").close();
    render();
  } catch (error) {
    errorText.textContent = error.message;
  } finally {
    submitButton.disabled = false;
  }
}

function showTrackFields() {
  const type = $("#type").value;
  $("#research-row").hidden = type !== "RESEARCH";
  $("#interest").required = type === "RESEARCH";
  $("#visa-row").hidden = type !== "INTERNSHIP";
}

function showEditor(s = null) {
  editingId = s?.studentId;
  $("#editor-title").textContent = s ? "Edit profile" : "Add student";
  $("#save").textContent = s ? "Save changes" : "Add student";
  $("#name").value = s?.name || "";
  $("#student-id").value = editingId || "";
  $("#student-id").readOnly = !!s;
  $("#gpa").value = s?.gpa ?? "";
  $("#type").value = s?.type || "GENERAL";
  $("#type").disabled = !!s;
  $("#interest").value = s?.researchInterest || "";
  $("#visa").checked = !!s?.needsVisaSponsorship;
  $("#mentor").value = s?.mentor?.name || "";
  $("#skills").value = s?.skills.join(", ") || "";
  showTrackFields();
  showDialog("#editor");
}

$("#type").onchange = showTrackFields;
$("#add").onclick = () => showEditor();
$("#student-form").onsubmit = event => {
  event.preventDefault();
  const data = {
    studentId: $("#student-id").value.trim(),
    name: $("#name").value.trim(),
    gpa: Number($("#gpa").value),
    type: $("#type").value,
    mentorName: $("#mentor").value || null,
    skills: $("#skills").value.split(",").map(s => s.trim()).filter(Boolean)
  };
  if (data.type === "RESEARCH") data.researchInterest = $("#interest").value.trim();
  if (data.type === "INTERNSHIP") data.needsVisaSponsorship = $("#visa").checked;
  submit(event.target, async () => {
    const student = editingId ? await api("students/" + editingId, "PUT", data) : await api("students", "POST", data);
    if (editingId) students[students.findIndex(s => s.studentId === editingId)] = student;
    else students.unshift(student);
    selectedId = student.studentId;
    clearFilters();
    $("#students-view").classList.add("show-profile");
    notify(editingId ? "Profile updated." : "Student added.");
  });
};

function removeStudent(s) {
  $("#confirm-title").textContent = "Delete student?";
  $("#confirm-detail").innerHTML = `<p>This removes <strong>${esc(s.name)}</strong> (${esc(s.studentId)})
    and all their applications. This action cannot be undone.</p>`;
  $("#confirm-action").textContent = "Delete student";
  $("#confirm-action").className = "danger";
  pendingAction = async () => {
    await api("students/" + s.studentId, "DELETE");
    students = students.filter(item => item !== s);
    $("#students-view").classList.remove("show-profile");
    notify("Student deleted.");
  };
  showDialog("#confirm");
}

function openApplication(s, code) {
  const choices = jobs.filter(j => !j.closed && !s.applications.some(a => a.code === j.code));
  if (choices.length === 0) {
    notify("No open opportunities left for this student.");
    return;
  }
  $("#confirm-title").textContent = "Add application";
  $("#confirm-action").textContent = "Submit application";
  $("#confirm-action").className = "primary";
  $("#confirm-detail").innerHTML = `
    <p>Applicant <strong>${esc(s.name)}</strong> · GPA ${s.gpa.toFixed(2)}</p>
    <label>Opportunity<select id="job-choice">${choices.map(j => option(j.code, j.title + " · " + j.organization)).join("")}</select></label>
    <p id="conditions"></p>`;
  const choice = $("#job-choice");
  if (code) choice.value = code;
  choice.onchange = () => {
    const job = choices.find(j => j.code === choice.value);
    $("#conditions").textContent = `Minimum GPA ${job.minimumGpa.toFixed(2)} · ${job.visaSponsorship
      ? "Visa support available" : "No visa support"} · Deadline ${shortDate(job.deadline)}`;
    $("#confirm .form-error").textContent = "";
  };
  choice.onchange();
  pendingAction = async () => {
    const result = await api("students/" + s.studentId + "/applications", "POST", {code: choice.value});
    s.applications.push(result);
    notify("Application submitted.");
  };
  showDialog("#confirm");
}

$("#confirm-form").onsubmit = event => {
  event.preventDefault();
  submit(event.target, pendingAction);
};

load();
