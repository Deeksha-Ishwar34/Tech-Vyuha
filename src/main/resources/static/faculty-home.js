const f$ = selector => document.querySelector(selector);
let facultyData;
let facultyFilter = 'PENDING';
let selectedApplicationId = null;
const facultyDialog = f$('#faculty-detail-dialog');

async function loadFacultyDashboard() {
  try {
    const response = await fetch('/api/faculty/dashboard', { credentials: 'same-origin' });
    if (response.status === 401) { location.replace('faculty.html'); return; }
    if (!response.ok) throw new Error('Unable to load faculty applications.');
    facultyData = await response.json();
    const f = facultyData.faculty;
    f$('#faculty-name').textContent = f.name;
    f$('#faculty-top-name').textContent = f.name;
    f$('#faculty-department').textContent = `Faculty · ${f.department}`;
    f$('#faculty-pending-count').textContent = facultyData.pending;
    f$('#faculty-approved-count').textContent = facultyData.approved;
    f$('#faculty-rejected-count').textContent = facultyData.rejected;
    f$('#pending-nav-count').textContent = facultyData.pending;
    f$('#faculty-profile-name').textContent = f.name;
    f$('#faculty-profile-email').textContent = f.email;
    const initial = f.name.replace(/^Dr\.\s*/,'').charAt(0).toUpperCase();
    document.querySelectorAll('.faculty-user-avatar,.faculty-profile-avatar').forEach(el => el.textContent = initial);
    renderFacultyRows();
    applyFacultyHash();
  } catch (error) { f$('#faculty-table-title').textContent = error.message; }
}

function renderFacultyRows() {
  const query = f$('#faculty-search').value.trim().toLowerCase();
  const items = facultyData.applications.filter(app =>
    (facultyFilter === 'ALL' || app.status === facultyFilter)
    && `${app.applicationNumber} ${app.student} ${app.purpose} ${app.status} ${app.usn}`.toLowerCase().includes(query));
  const tbody = f$('#faculty-application-rows');
  tbody.replaceChildren();
  for (const app of items) {
    const tr = document.createElement('tr');
    const statusText = app.status === 'APPROVED' ? '✓ Approved' : app.status === 'PENDING' ? '◷ Pending' : '× Rejected';
    const action = app.status === 'PENDING'
      ? `<div class="review-buttons"><button class="view-details-button" data-detail="${app.id}">View Details</button><button class="approve-button" data-approve="${app.id}">Approve</button></div>`
      : `<button class="view-details-button" data-detail="${app.id}">View Details</button>`;
    tr.innerHTML = `<td>${safe(app.applicationNumber)}</td><td>${safe(app.student)}</td><td>${safe(app.purpose)}</td><td>${safe(app.appliedAt)}</td><td><span class="status-pill ${app.status.toLowerCase()}">${statusText}</span></td><td class="action-column">${action}</td>`;
    tbody.append(tr);
  }
  f$('#faculty-empty').hidden = items.length > 0;
  f$('#faculty-table-title').textContent = facultyFilter === 'PENDING' ? 'Pending Applications' : facultyFilter === 'ALL' ? 'All Applications' : `${facultyFilter[0]}${facultyFilter.slice(1).toLowerCase()} Applications`;
  f$('.faculty-filter').hidden = false;
}

function safe(value) { return String(value ?? '').replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c])); }
function setFacultyView(view) {
  f$('#faculty-dashboard-view').hidden = view === 'profile';
  f$('#faculty-profile-view').hidden = view !== 'profile';
  document.querySelectorAll('.side-nav [data-view]').forEach(link => link.classList.toggle('active', link.dataset.view === view || (view === 'dashboard' && link.dataset.view === 'dashboard')));
  if (view === 'pending' || view === 'dashboard') setFilter('PENDING');
  if (view === 'all') setFilter('ALL');
}
function setFilter(filter) {
  facultyFilter = filter;
  document.querySelectorAll('.filter-chip').forEach(button => button.classList.toggle('active', button.dataset.filter === filter));
  if (facultyData) renderFacultyRows();
}
function applyFacultyHash() {
  const view = location.hash.slice(1);
  const active = ['pending','all','profile'].includes(view) ? view : 'dashboard';
  setFacultyView(active);
}

document.querySelectorAll('.side-nav [data-view]').forEach(link => link.addEventListener('click', event => {
  event.preventDefault(); history.pushState({}, '', `#${link.dataset.view}`); setFacultyView(link.dataset.view);
}));
window.addEventListener('popstate', applyFacultyHash);
document.querySelectorAll('.filter-chip').forEach(button => button.addEventListener('click', () => setFilter(button.dataset.filter)));
f$('#faculty-view-all').addEventListener('click', () => { history.pushState({}, '', '#all'); setFacultyView('all'); f$('#faculty-applications').scrollIntoView({behavior:'smooth'}); });
f$('#faculty-profile-shortcut').addEventListener('click', () => { history.pushState({}, '', '#profile'); setFacultyView('profile'); });
f$('#faculty-search').addEventListener('input', renderFacultyRows);
f$('#faculty-application-rows').addEventListener('click', async event => {
  const detail = event.target.closest('[data-detail]');
  const approve = event.target.closest('[data-approve]');
  if (detail) await openDetails(detail.dataset.detail);
  if (approve) await submitDecision(approve.dataset.approve, 'APPROVED');
});

async function openDetails(id) {
  const response = await fetch(`/api/faculty/applications/${id}`);
  if (!response.ok) return;
  const app = await response.json();
  selectedApplicationId = app.id;
  f$('#detail-application-number').textContent = app.applicationNumber;
  f$('#detail-student').textContent = `${app.studentName} · ${app.studentEmail}`;
  f$('#detail-usn').textContent = app.usn || '—';
  f$('#detail-type').textContent = app.type || '—';
  f$('#detail-department').textContent = app.department || '—';
  f$('#detail-semester').textContent = [app.semester ? `Semester ${app.semester}` : '', app.section ? `Section ${app.section}` : ''].filter(Boolean).join(' · ') || '—';
  f$('#detail-from').textContent = app.fromDate;
  f$('#detail-to').textContent = app.toDate;
  f$('#detail-purpose').textContent = app.purpose;
  f$('#detail-document').innerHTML = app.supportingDocumentUrl ? `<a class="outline-action" href="${app.supportingDocumentUrl}">↓ Download Supporting Document</a>` : '<span class="field-help">No supporting document was attached.</span>';
  f$('#detail-declaration').textContent = app.declarationAccepted ? '✓ Student declaration accepted' : 'Declaration not recorded';
  f$('#review-feedback').value = app.reviewNote || '';
  const pending = app.status === 'PENDING';
  f$('#review-feedback').disabled = !pending;
  f$('#reject-application').hidden = !pending;
  f$('#approve-application').hidden = !pending;
  f$('#faculty-message').textContent = pending ? '' : `This application is ${app.status.toLowerCase()}.`;
  facultyDialog.showModal();
}

async function submitDecision(id, decision) {
  const feedback = f$('#review-feedback').value.trim();
  if (decision === 'REJECTED' && !feedback) {
    f$('#faculty-message').textContent = 'Add feedback before rejecting this request.';
    f$('#faculty-message').className = 'form-message error';
    if (!facultyDialog.open) await openDetails(id);
    return;
  }
  const csrf = await fetch('/api/csrf', {credentials:'same-origin'}).then(r => r.json());
  const response = await fetch(`/api/faculty/applications/${id}/decision`, {
    method: 'POST', credentials: 'same-origin', headers: {'Content-Type':'application/json','X-XSRF-TOKEN':csrf.token},
    body: JSON.stringify({decision, feedback})
  });
  const result = await response.json();
  if (!response.ok) { f$('#faculty-message').textContent = result.error || 'Could not update this application.'; return; }
  facultyDialog.close();
  await loadFacultyDashboard();
}

f$('#approve-application').addEventListener('click', () => selectedApplicationId && submitDecision(selectedApplicationId, 'APPROVED'));
f$('#reject-application').addEventListener('click', () => selectedApplicationId && submitDecision(selectedApplicationId, 'REJECTED'));
f$('#faculty-close-dialog').addEventListener('click', () => facultyDialog.close());
facultyDialog.addEventListener('click', event => { if (event.target === facultyDialog) facultyDialog.close(); });
f$('#faculty-menu-toggle').addEventListener('click', () => f$('#faculty-sidebar').classList.toggle('open'));
f$('#faculty-logout').addEventListener('click', async () => {
  const csrf = await fetch('/api/csrf').then(r => r.json());
  await fetch('/api/logout', {method:'POST', credentials:'same-origin', headers:{'X-XSRF-TOKEN':csrf.token}});
  location.replace('faculty.html');
});
loadFacultyDashboard();
