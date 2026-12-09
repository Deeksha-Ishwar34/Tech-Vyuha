const form = document.querySelector('#application-form');
const message = document.querySelector('#form-message');
const submit = document.querySelector('#submit-application');
const fromDate = document.querySelector('#from-date');
const toDate = document.querySelector('#to-date');
const documentInput = document.querySelector('#supporting-document');

fromDate.addEventListener('change', () => { toDate.min = fromDate.value; });
toDate.addEventListener('change', () => { fromDate.max = toDate.value; });
documentInput.addEventListener('change', () => {
  const file = documentInput.files[0];
  document.querySelector('#file-name').textContent = file ? file.name : 'Choose a supporting document (PDF)';
});
form.addEventListener('submit', async event => {
  event.preventDefault();
  message.textContent = '';
  if (!form.reportValidity()) return;
  if (toDate.value < fromDate.value) { message.textContent = 'The end date must be on or after the start date.'; message.className = 'form-message error'; return; }
  const file = documentInput.files[0];
  if (!file || file.type !== 'application/pdf' || !file.name.toLowerCase().endsWith('.pdf') || file.size > 10 * 1024 * 1024) {
    message.textContent = 'Choose a valid PDF supporting document up to 10 MB.'; message.className = 'form-message error'; return;
  }
  submit.disabled = true; submit.textContent = 'Submitting…';
  try {
    const csrf = await fetch('/api/csrf', { credentials: 'same-origin' }).then(r => r.json());
    const body = new FormData(form);
    body.set('declarationAccepted', document.querySelector('#declaration').checked ? 'true' : 'false');
    const response = await fetch('/api/student/applications', { method: 'POST', credentials: 'same-origin', headers: { 'X-XSRF-TOKEN': csrf.token }, body });
    const result = await response.json();
    if (!response.ok) throw new Error(result.error || 'Unable to submit your application.');
    message.textContent = 'Your NOC application has been submitted.'; message.className = 'form-message success';
    window.setTimeout(() => location.assign('student-home.html#applications'), 700);
  } catch (error) { message.textContent = error.message; message.className = 'form-message error'; }
  finally { submit.disabled = false; submit.innerHTML = 'Submit Application <span>→</span>'; }
});
document.querySelector('#menu-toggle')?.addEventListener('click', () => document.querySelector('.sidebar').classList.toggle('open'));
document.querySelector('#logout-button').addEventListener('click', async () => {
  const csrf = await fetch('/api/csrf').then(r => r.json());
  await fetch('/api/logout', { method: 'POST', credentials: 'same-origin', headers: { 'X-XSRF-TOKEN': csrf.token } });
  location.replace('student.html');
});
