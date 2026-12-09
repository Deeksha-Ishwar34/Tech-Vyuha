const verifyForm = document.querySelector('#verify-form');
const nocIdInput = document.querySelector('#noc-id');
const resultCard = document.querySelector('#verification-result');

function showResult(result) {
  resultCard.className = `verification-result ${result.valid ? 'valid' : 'invalid'}`;
  resultCard.innerHTML = result.valid
    ? `<div class="result-heading"><span class="result-symbol" aria-hidden="true">✓</span><div><h2 class="result-title">Valid NOC</h2><p class="result-subtitle">This certificate matches college records.</p></div></div><div class="result-grid"><div class="result-field"><small>NOC ID</small><b data-field="certificateId"></b></div><div class="result-field"><small>Student</small><b data-field="student"></b></div><div class="result-field"><small>USN</small><b data-field="usn"></b></div><div class="result-field"><small>NOC Type</small><b data-field="nocType"></b></div><div class="result-field"><small>Approved By</small><b data-field="approvedBy"></b></div><div class="result-field"><small>Issued On</small><b data-field="issuedOn"></b></div><div class="result-field"><small>Valid From</small><b data-field="fromDate"></b></div><div class="result-field"><small>Valid Till</small><b data-field="toDate"></b></div><div class="result-field result-purpose"><small>Purpose</small><b data-field="purpose"></b></div></div>`
    : `<div class="result-heading"><span class="result-symbol" aria-hidden="true">×</span><div><h2 class="result-title">Invalid NOC</h2><p class="result-subtitle result-error" data-field="message"></p></div></div>`;
  if (result.valid) {
    for (const key of ['certificateId', 'student', 'usn', 'nocType', 'approvedBy', 'issuedOn', 'fromDate', 'toDate', 'purpose']) {
      resultCard.querySelector(`[data-field="${key}"]`).textContent = result[key] || '—';
    }
  } else {
    resultCard.querySelector('[data-field="message"]').textContent = result.message || 'This NOC ID is invalid.';
  }
  resultCard.hidden = false;
}

async function verifyNoc(id) {
  const nocId = id.trim();
  if (!nocId) { showResult({valid:false,message:'Enter an NOC ID to verify.'}); return; }
  verifyForm.classList.add('verify-loading');
  const button = verifyForm.querySelector('button');
  const originalText = button.innerHTML;
  button.textContent = 'Checking…';
  try {
    const response = await fetch(`/api/verify?nocId=${encodeURIComponent(nocId)}`);
    if (!response.ok) throw new Error('Verification service is unavailable. Please try again.');
    showResult(await response.json());
  } catch (error) {
    showResult({valid:false,message:error.message});
  } finally {
    button.innerHTML = originalText;
    verifyForm.classList.remove('verify-loading');
  }
}

verifyForm.addEventListener('submit', event => {
  event.preventDefault();
  verifyNoc(nocIdInput.value);
});

const queryId = new URLSearchParams(location.search).get('nocId');
if (queryId) {
  nocIdInput.value = queryId;
  verifyNoc(queryId);
}
