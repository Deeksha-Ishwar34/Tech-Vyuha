const facultyForm = document.querySelector('#faculty-form');
const emailInput = document.querySelector('#faculty-email');
const passwordInput = document.querySelector('#faculty-password');
const rememberInput = document.querySelector('#remember-me');
const submitButton = document.querySelector('#submit-button');
const message = document.querySelector('#form-message');
const showPassword = document.querySelector('.show-password');
let csrfToken;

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

facultyForm.addEventListener('submit', async (event) => {
  event.preventDefault();
  message.textContent = '';
  message.classList.remove('success');
  submitButton.disabled = true;
  submitButton.textContent = 'Signing in…';

  try {
    const csrfResponse = await fetch('/api/csrf', { credentials: 'same-origin' });
    const csrf = await csrfResponse.json();
    csrfToken = csrf.token;
    const response = await fetch('/api/faculty/signin', {
      method: 'POST',
      credentials: 'same-origin',
      headers: { 'Content-Type': 'application/json', 'X-XSRF-TOKEN': csrfToken },
      body: JSON.stringify({
        email: emailInput.value.trim(),
        password: passwordInput.value,
        remember: rememberInput.checked,
      }),
    });
    const result = await response.json();
    if (!response.ok) throw new Error(result.error || 'Unable to sign in. Check your details and try again.');
    message.classList.add('success');
    message.textContent = 'Faculty sign-in successful.';
    submitButton.textContent = 'Signed In';
    window.location.assign('faculty-home.html');
  } catch (error) {
    message.textContent = error.message === 'Failed to fetch'
      ? 'The account service is unavailable. Start the application and try again.'
      : error.message;
    submitButton.disabled = false;
    submitButton.textContent = 'Sign In as Faculty';
  }
});
