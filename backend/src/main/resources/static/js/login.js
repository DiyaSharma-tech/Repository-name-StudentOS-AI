const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const INDIAN_MOBILE_REGEX = /^[6-9]\d{9}$/;

const formMessage = document.getElementById("form-message");
const phoneInput = document.getElementById("phone");
const ADMIN_ROLES = ["SUPER_ADMIN", "ADMIN", "MODERATOR", "PLACEMENT_ADMIN", "CONTENT_MODERATOR"];

function redirectAfterLogin(user) {
  const target = (user && ADMIN_ROLES.includes(user.role)) ? "/admin.html" : "/dashboard.html";
  window.location.href = target;
}

// Auto-redirect if already authenticated
(async function checkExistingSession() {
  if (auth.isAuthenticated()) {
    try {
      const me = await auth.getCurrentUser();
      if (me) {
        redirectAfterLogin(me);
      }
    } catch (_) {
      // Invalid/expired token, let user log in
      auth.clearSession();
    }
  }
})();

phoneInput.addEventListener("input", () => {
  phoneInput.value = phoneInput.value.replace(/\D/g, "").slice(0, 10);
});

function showMessage(type, text) {
  formMessage.textContent = text;
  formMessage.className = `form-message ${type}`;
}

function setFieldError(inputId, errorId, message) {
  const input = document.getElementById(inputId);
  const errorEl = document.getElementById(errorId);
  if (input) {
    input.classList.toggle("field-invalid", !!message);
    input.closest(".phone-control")?.classList.toggle("field-invalid", !!message);
  }
  if (errorEl) {
    errorEl.textContent = message || "";
    errorEl.classList.toggle("visible", !!message);
  }
}

/* ---- tabs ---- */
const emailPanel = document.getElementById("email-form");
const phonePanel = document.getElementById("phone-form");
const emailMode = document.getElementById("email-mode");
const phoneMode = document.getElementById("phone-mode");
const emailPasswordField = document.getElementById("email-password-field");
const phonePasswordField = document.getElementById("phone-password-field");
const emailOtpSection = document.getElementById("email-otp-section");
const phoneOtpSection = document.getElementById("phone-otp-section");

function syncEmailMode() {
  const otpMode = emailMode.value === "otp";
  emailPasswordField.style.display = otpMode ? "none" : "block";
  emailOtpSection.style.display = "none";
  document.getElementById("email-submit").textContent = otpMode ? "Send Email OTP" : "Login";
  setFieldError("password", "password-error", "");
  setFieldError("email-otp", "email-otp-error", "");
}
emailMode.addEventListener("change", syncEmailMode);
syncEmailMode();

function syncPhoneMode() {
  const otpMode = phoneMode.value === "otp";
  phonePasswordField.style.display = otpMode ? "none" : "block";
  phoneOtpSection.style.display = "none";
  document.getElementById("phone-submit").textContent = otpMode ? "Send OTP" : "Login";
  setFieldError("phone-password", "phone-password-error", "");
  setFieldError("phone-otp", "phone-otp-error", "");
}
phoneMode.addEventListener("change", syncPhoneMode);
syncPhoneMode();

document.getElementById("tab-email").addEventListener("click", () => {
  document.getElementById("tab-email").classList.add("active");
  document.getElementById("tab-phone").classList.remove("active");
  emailPanel.classList.add("active");
  phonePanel.classList.remove("active");
  showMessage("", "");
});

document.getElementById("tab-phone").addEventListener("click", () => {
  document.getElementById("tab-phone").classList.add("active");
  document.getElementById("tab-email").classList.remove("active");
  phonePanel.classList.add("active");
  emailPanel.classList.remove("active");
  showMessage("", "");
});

/* ---- email login ---- */
document.getElementById("email-form").addEventListener("submit", async (e) => {
  e.preventDefault();
  showMessage("", "");
  setFieldError("email", "email-error", "");
  setFieldError("password", "password-error", "");

  const email = document.getElementById("email").value.trim();
  const password = document.getElementById("password").value;
  const useOtp = emailMode.value === "otp";

  let hasError = false;
  if (!email) {
    setFieldError("email", "email-error", "Email is required");
    hasError = true;
  } else if (!EMAIL_REGEX.test(email)) {
    setFieldError("email", "email-error", "Enter a valid email address");
    hasError = true;
  }
  if (!useOtp && !password) {
    setFieldError("password", "password-error", "Password is required");
    hasError = true;
  }
  if (hasError) return;

  const btn = document.getElementById("email-submit");
  btn.disabled = true;
  btn.textContent = useOtp ? "Sending OTP..." : "Logging in...";
  try {
    if (useOtp) {
      const data = await api.post("/api/auth/email/send-login-otp", { identifier: email });
      emailOtpSection.style.display = "block";
      document.getElementById("email-otp").value = data.data?.devOtp || "123456";
      showMessage("info", "Email OTP sent. Mock OTP: " + (data.data?.devOtp || "123456"));
    } else {
      const user = await auth.login(email, password);
      showMessage("success", "Login successful!");
      redirectAfterLogin(user);
    }
  } catch (err) {
    showMessage("error", err.message || "Invalid credentials");
  } finally {
    btn.disabled = false;
    btn.textContent = useOtp ? "Send Email OTP" : "Login";
  }
});

document.getElementById("email-verify-btn").addEventListener("click", async () => {
  const email = document.getElementById("email").value.trim();
  const code = document.getElementById("email-otp").value.trim();
  setFieldError("email-otp", "email-otp-error", "");
  if (!/^\d{6}$/.test(code)) {
    setFieldError("email-otp", "email-otp-error", "Enter the complete 6-digit OTP");
    return;
  }
  const btn = document.getElementById("email-verify-btn");
  btn.disabled = true;
  btn.textContent = "Verifying...";
  try {
    const user = await auth.loginWithEmailOtp(email, code);
    showMessage("success", "Login successful!");
    redirectAfterLogin(user);
  } catch (err) {
    showMessage("error", err.message || "Invalid or expired OTP");
  } finally {
    btn.disabled = false;
    btn.textContent = "Verify Email OTP & Login";
  }
});

/* ---- phone login (password & OTP) ---- */
const otpInputs = document.querySelectorAll(".otp-input");
otpInputs.forEach((input, index) => {
  input.addEventListener("input", () => {
    input.value = input.value.replace(/\D/g, "");
    if (input.value && index < otpInputs.length - 1) otpInputs[index + 1].focus();
  });
  input.addEventListener("keydown", (e) => {
    if (e.key === "Backspace" && !input.value && index > 0) otpInputs[index - 1].focus();
  });
});

let countdownTimer = null;

function startCountdown() {
  let remaining = 60;
  const el = document.getElementById("phone-countdown");
  el.textContent = `You can request a new OTP in ${remaining}s`;
  clearInterval(countdownTimer);
  countdownTimer = setInterval(() => {
    remaining -= 1;
    if (remaining <= 0) {
      clearInterval(countdownTimer);
      el.textContent = "";
      return;
    }
    el.textContent = `You can request a new OTP in ${remaining}s`;
  }, 1000);
}

document.getElementById("phone-form").addEventListener("submit", async (e) => {
  e.preventDefault();
  showMessage("", "");
  setFieldError("phone", "phone-error", "");
  setFieldError("phone-password", "phone-password-error", "");

  const rawPhone = phoneInput.value.trim();
  if (!rawPhone) {
    setFieldError("phone", "phone-error", "Phone number is required");
    return;
  }
  if (!INDIAN_MOBILE_REGEX.test(rawPhone) && !/^\+?[0-9]{10,13}$/.test(rawPhone)) {
    setFieldError("phone", "phone-error", "Enter a valid 10-digit mobile number");
    return;
  }

  const phone = rawPhone.startsWith("+") ? rawPhone : (rawPhone.length === 10 ? `+91${rawPhone}` : rawPhone);
  const useOtp = phoneMode.value === "otp";
  const password = document.getElementById("phone-password").value;

  if (!useOtp && !password) {
    setFieldError("phone-password", "phone-password-error", "Password is required");
    return;
  }

  const btn = document.getElementById("phone-submit");
  btn.disabled = true;
  btn.textContent = useOtp ? "Sending OTP..." : "Logging in...";

  try {
    if (useOtp) {
      const data = await api.post("/api/auth/phone/send-login-otp", { identifier: phone });
      phoneOtpSection.style.display = "block";
      showMessage("info", "OTP sent. Mock OTP: " + (data.data?.devOtp || "123456"));
      otpInputs.forEach((input, index) => {
        input.value = String(data.data?.devOtp || "123456")[index] || "";
      });
      startCountdown();
    } else {
      const user = await auth.login(phone, password);
      showMessage("success", "Login successful!");
      redirectAfterLogin(user);
    }
  } catch (err) {
    showMessage("error", err.message || "Invalid phone number or credentials");
  } finally {
    btn.disabled = false;
    btn.textContent = useOtp ? "Send OTP" : "Login";
  }
});

document.getElementById("phone-verify-btn").addEventListener("click", async () => {
  const rawPhone = phoneInput.value.trim();
  const phone = rawPhone.startsWith("+") ? rawPhone : (rawPhone.length === 10 ? `+91${rawPhone}` : rawPhone);
  const code = Array.from(otpInputs).map((i) => i.value).join("");
  setFieldError("phone-otp", "phone-otp-error", "");

  if (!/^\d{6}$/.test(code)) {
    setFieldError("phone-otp", "phone-otp-error", "Enter the complete 6-digit OTP");
    return;
  }

  const btn = document.getElementById("phone-verify-btn");
  btn.disabled = true;
  btn.textContent = "Verifying...";
  try {
    const user = await auth.loginWithPhoneOtp(phone, code);
    showMessage("success", "Login successful!");
    redirectAfterLogin(user);
  } catch (err) {
    showMessage("error", err.message || "Invalid or expired OTP");
    otpInputs.forEach((i) => (i.value = ""));
    otpInputs[0]?.focus();
  } finally {
    btn.disabled = false;
    btn.textContent = "Verify & Login";
  }
});
