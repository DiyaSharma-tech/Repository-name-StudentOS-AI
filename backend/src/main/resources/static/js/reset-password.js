const form = document.getElementById("reset-form");
const tokenInput = document.getElementById("token");
const newPasswordInput = document.getElementById("new-password");
const confirmPasswordInput = document.getElementById("confirm-password");
const tokenError = document.getElementById("token-error");
const passwordError = document.getElementById("password-error");
const confirmError = document.getElementById("confirm-error");
const formMessage = document.getElementById("form-message");

const savedToken = sessionStorage.getItem("pending_reset_token");
if (savedToken) {
  tokenInput.value = savedToken;
}

form.addEventListener("submit", async (e) => {
  e.preventDefault();
  tokenError.textContent = "";
  passwordError.textContent = "";
  confirmError.textContent = "";
  formMessage.textContent = "";

  const token = tokenInput.value.trim();
  const newPassword = newPasswordInput.value;
  const confirmPassword = confirmPasswordInput.value;

  if (!token) {
    tokenError.textContent = "Reset token is required";
    return;
  }
  if (!newPassword || newPassword.length < 6) {
    passwordError.textContent = "Password must be at least 6 characters";
    return;
  }
  if (newPassword !== confirmPassword) {
    confirmError.textContent = "Passwords do not match";
    return;
  }

  try {
    await api.post("/api/auth/reset-password", { token, newPassword });
    sessionStorage.removeItem("pending_reset_token");
    formMessage.textContent = "Password reset successfully! Redirecting to login...";
    formMessage.className = "form-message success";
    setTimeout(() => {
      window.location.href = "/login.html";
    }, 2000);
  } catch (err) {
    formMessage.textContent = err.message || "Failed to reset password";
    formMessage.className = "form-message error";
  }
});
