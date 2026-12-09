const $ = (selector) => document.querySelector(selector);
const rows = $('#application-rows');
const search = $('#application-search');
const dialog = $('#status-dialog');
let data;
let currentView = 'dashboard';

async function loadDashboard() {
  try {
    const response = await fetch('/api/student/dashboard');
    if (response.status === 401) { location.replace('student.html'); return; }
    if (!response.ok) throw new Error('Could not load dashboard.');
    data = await response.json();
    const student = data.student;
    $('#student-name').textContent = student.name.split(' ')[0];
    $('#top-name').textContent = student.name.split(' ')[0];
    $('#student-meta').textContent = `Student · ${student.department || 'Student'}${student.yearOfStudy ? ` · ${student.yearOfStudy}${ordinal(student.yearOfStudy)} Year` : ''}`;
    $('#total-count').textContent = data.total;
    $('#approved-count').textContent = data.approved;
    $('#pending-count').textContent = data.pending;
    $('#profile-name').textContent = student.name;
    $('#profile-email').textContent = student.email;
    $('#profile-course').textContent = [student.department, student.yearOfStudy ? `${student.yearOfStudy}${ordinal(student.yearOfStudy)} Year` : ''].filter(Boolean).join(' · ');
    $('#profile-avatar').textContent = student.name.charAt(0).toUpperCase();
    $('.user-avatar').textContent = student.name.charAt(0).toUpperCase();
    renderRows();
    applyHash();
  } catch (error) { $('#table-title').textContent = error.message; }
}

function ordinal(value) { return value === 1 ? 'st' : value === 2 ? 'nd' : value === 3 ? 'rd' : 'th'; }
function renderRows() {
  const query = search.value.trim().toLowerCase();
  let items = data.applications.filter(a => `${a.applicationNumber} ${a.purpose} ${a.status}`.toLowerCase().includes(query));
  if (currentView === 'certificates') items = items.filter(a => a.status === 'APPROVED');
  rows.innerHTML = '';
  for (const app of items) {
    const tr = document.createElement('tr');
    const purpose = app.purpose.replace(/\s*\(([^)]*)\)/, '<br>($1)');
    const action = app.status === 'APPROVED'
      ? `<a class="download-action" href="/api/student/applications/${app.id}/certificate">Download Certificate</a>`
      : `<button class="track-action" data-track="${app.id}" type="button">Track Status</button>`;
    tr.innerHTML = `<td>${escapeHtml(app.applicationNumber)}</td><td>${escapeHtml(app.purpose).replace(/\s*\(([^)]*)\)/, '<br>($1)')}</td><td>${escapeHtml(app.appliedAt)}</td><td><span class="status-pill ${app.status.toLowerCase()}">${app.status === 'APPROVED' ? '✓ Approved' : app.status === 'PENDING' ? '◷ Pending' : '× Rejected'}</span></td><td class="action-column">${action}</td>`;
    rows.append(tr);
  }
  $('#empty-state').hidden = items.length > 0;
  if (!items.length && data.applications.length) $('#empty-state').querySelector('b').textContent = currentView === 'certificates' ? 'No certificates yet' : 'No matching applications';
}
function escapeHtml(value) { return String(value).replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c])); }
function activate(view) {
  currentView = view;
  $('#dashboard-view').hidden = view === 'profile';
  $('#profile-view').hidden = view !== 'profile';
  $('#table-title').textContent = view === 'certificates' ? 'Your Approved Certificates' : view === 'applications' ? 'Your Applications' : 'Your Recent Applications';
  document.querySelectorAll('.nav-link[data-view]').forEach(link => link.classList.toggle('active', link.dataset.view === view || (view === 'dashboard' && link.dataset.view === 'dashboard')));
  if (data) renderRows();
}
function applyHash() {
  const view = location.hash.slice(1);
  activate(['applications', 'certificates', 'profile'].includes(view) ? view : 'dashboard');
}
document.querySelectorAll('[data-view]').forEach(link => link.addEventListener('click', event => {
  event.preventDefault(); history.pushState({}, '', `#${link.dataset.view}`); activate(link.dataset.view);
}));
$('#view-all').addEventListener('click', () => { history.pushState({}, '', '#applications'); activate('applications'); $('#applications').scrollIntoView({ behavior: 'smooth' }); });
$('#profile-shortcut').addEventListener('click', () => { history.pushState({}, '', '#profile'); activate('profile'); });
window.addEventListener('popstate', applyHash);
search.addEventListener('input', renderRows);
rows.addEventListener('click', async event => {
  const button = event.target.closest('[data-track]'); if (!button) return;
  const response = await fetch(`/api/student/applications/${button.dataset.track}`);
  if (!response.ok) return;
  const app = await response.json();
  $('#dialog-id').textContent = app.applicationNumber;
  $('#dialog-purpose').textContent = app.purpose;
  $('#dialog-dates').textContent = `Valid dates: ${app.fromDate} – ${app.toDate}`;
  $('#tracking-steps').innerHTML = `<div class="step done"><i>✓</i><b>Application submitted</b><small>${app.appliedAt}</small></div><div class="step ${app.status === 'APPROVED' ? 'done' : app.status === 'REJECTED' ? 'rejected' : 'current'}"><i>${app.status === 'APPROVED' ? '✓' : app.status === 'REJECTED' ? '×' : '◷'}</i><b>${app.status === 'PENDING' ? 'Awaiting department sign-off' : app.status === 'APPROVED' ? 'Approved' : 'Request declined'}</b><small>${app.status === 'PENDING' ? 'Your request is being reviewed.' : 'Status updated'}</small></div>`;
  dialog.showModal();
});
$('#close-dialog').addEventListener('click', () => dialog.close());
dialog.addEventListener('click', event => { if (event.target === dialog) dialog.close(); });
$('#menu-toggle').addEventListener('click', () => $('#sidebar').classList.toggle('open'));
$('#logout-button').addEventListener('click', async () => {
  const csrf = await fetch('/api/csrf').then(r => r.json());
  await fetch('/api/logout', { method: 'POST', credentials: 'same-origin', headers: { 'X-XSRF-TOKEN': csrf.token } });
  location.replace('student.html');
});
loadDashboard();
