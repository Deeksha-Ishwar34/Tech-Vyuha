const form = document.querySelector('#auth-form');
const signinTab = document.querySelector('#signin-tab');
const signupTab = document.querySelector('#signup-tab');
const nameField = document.querySelector('#name-field');
const confirmField = document.querySelector('#confirm-field');
const options = document.querySelector('#signin-options');
const prompt = document.querySelector('#switch-prompt');
const switchModeButton = document.querySelector('#switch-mode');
const submitButton = document.querySelector('#submit-button');
const message = document.querySelector('#form-message');
const passwordInput = document.querySelector('#student-password');
const showPassword = document.querySelector('.show-password');
let mode = 'signin';
let csrfToken;

async function getCsrfToken() {
  if (csrfToken) return csrfToken;
  const response = await fetch('/api/csrf', { credentials: 'same-origin' });
  if (!response.ok) throw new Error('Could not prepare a secure sign-in request.');
  const result = await response.json();
  csrfToken = result.token;
  return csrfToken;
}

function setMode(nextMode) {
  mode = nextMode;
  const signingUp = mode === 'signup';
  signinTab.classList.toggle('is-active', !signingUp);
  signupTab.classList.toggle('is-active', signingUp);
  signinTab.setAttribute('aria-selected', String(!signingUp));
  signupTab.setAttribute('aria-selected', String(signingUp));
  nameField.hidden = !signingUp;
  confirmField.hidden = !signingUp;
  options.hidden = signingUp;
  document.querySelector('#card-subtitle').textContent = signingUp ? 'Create your student account' : 'Sign in to continue';
  document.querySelector('#portal-title').textContent = signingUp ? 'Create Account' : 'Student Portal';
  document.querySelector('#student-password').autocomplete = signingUp ? 'new-password' : 'current-password';
  submitButton.textContent = signingUp ? 'Create Account' : 'Sign In';
  prompt.innerHTML = signingUp
    ? 'Already have an account? <button class="text-button" id="switch-mode" type="button">Sign In</button>'
    : 'Don\'t have an account? <button class="text-button" id="switch-mode" type="button">Sign Up</button>';
  prompt.querySelector('#switch-mode').addEventListener('click', () => setMode(signingUp ? 'signin' : 'signup'));
  message.textContent = '';
  message.classList.remove('success');
}

signinTab.addEventListener('click', () => setMode('signin'));
signupTab.addEventListener('click', () => setMode('signup'));
switchModeButton.addEventListener('click', () => setMode(mode === 'signin' ? 'signup' : 'signin'));

showPassword.addEventListener('click', () => {
  const show = passwordInput.type === 'password';
  passwordInput.type = show ? 'text' : 'password';
  showPassword.setAttribute('aria-pressed', String(show));
  showPassword.setAttribute('aria-label', show ? 'Hide password' : 'Show password');
});

document.querySelector('#forgot-password').addEventListener('click', () => {
  message.classList.remove('success');
  message.textContent = 'Password reset is not configured yet. Please contact your institution.';
});

async function checkExistingSession() {
  try {
    const response = await fetch('/api/session');
    const result = await response.json();
    if (result.authenticated) window.location.replace('student-home.html');
  } catch {
    // Leave the form available so the user sees a clear message on submit.
  }
}

form.addEventListener('submit', async (event) => {
  event.preventDefault();
  message.textContent = '';
  message.classList.remove('success');
  const email = document.querySelector('#student-email').value.trim();
  const password = passwordInput.value;
  const payload = { email, password, remember: document.querySelector('#remember-me').checked };

  if (mode === 'signup') {
    payload.name = document.querySelector('#student-name').value.trim();
    payload.confirmPassword = document.querySelector('#student-confirm').value;
    if (!payload.name) { message.textContent = 'Please enter your full name.'; return; }
    if (password.length < 8) { message.textContent = 'Use a password with at least 8 characters.'; return; }
    if (password !== payload.confirmPassword) { message.textContent = 'Your passwords do not match.'; return; }
  }

  submitButton.disabled = true;
  submitButton.textContent = mode === 'signup' ? 'Creating account…' : 'Signing in…';
  try {
    const token = await getCsrfToken();
    const response = await fetch(`/api/${mode}`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', 'X-XSRF-TOKEN': token },
      credentials: 'same-origin',
      body: JSON.stringify(payload),
    });
    const result = await response.json();
    if (!response.ok) throw new Error(result.error || 'Unable to complete your request.');
    window.location.assign('student-home.html');
  } catch (error) {
    message.textContent = error.message === 'Failed to fetch'
      ? 'The account service is unavailable. Start the application server and try again.'
      : error.message;
    submitButton.disabled = false;
    submitButton.textContent = mode === 'signup' ? 'Create Account' : 'Sign In';
  }
});

checkExistingSession();
