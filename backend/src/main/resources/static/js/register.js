const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const INDIAN_MOBILE_REGEX = /^[6-9]\d{9}$/;

const form = document.getElementById("register-form");
const formMessage = document.getElementById("form-message");
const phoneInput = document.getElementById("phone");

phoneInput.addEventListener("input", () => {
  phoneInput.value = phoneInput.value.replace(/\D/g, "").slice(0, 10);
});

function showMessage(type, text) {
  formMessage.textContent = text;
  formMessage.className = `form-message ${type}`;
}

function setFieldError(id, message) {
  const input = document.getElementById(id);
  const errorEl = document.getElementById(`${id}-error`);
  input.classList.toggle("field-invalid", !!message);
  input.closest(".phone-control")?.classList.toggle("field-invalid", !!message);
  errorEl.textContent = message || "";
  errorEl.classList.toggle("visible", !!message);
}

function clearErrors() {
  ["name", "email", "phone", "password", "confirmPassword"].forEach((id) => setFieldError(id, ""));
}

form.addEventListener("submit", async (e) => {
  e.preventDefault();
  clearErrors();
  showMessage("", "");

  const values = {
    name: document.getElementById("name").value.trim(),
    email: document.getElementById("email").value.trim(),
    phone: phoneInput.value.trim(),
    password: document.getElementById("password").value,
    confirmPassword: document.getElementById("confirmPassword").value,
  };

  let hasError = false;
  if (!values.name) {
    setFieldError("name", "Full name is required");
    hasError = true;
  } else if (values.name.length < 2) {
    setFieldError("name", "Full name must be at least 2 characters");
    hasError = true;
  }
  if (!values.email) {
    setFieldError("email", "Email address is required");
    hasError = true;
  } else if (!EMAIL_REGEX.test(values.email)) {
    setFieldError("email", "Enter a valid email address");
    hasError = true;
  }
  if (!values.phone) {
    setFieldError("phone", "Phone number is required");
    hasError = true;
  } else if (!INDIAN_MOBILE_REGEX.test(values.phone)) {
    setFieldError("phone", "Enter a valid 10-digit Indian mobile number");
    hasError = true;
  }
  if (!values.password) {
    setFieldError("password", "Password is required");
    hasError = true;
  } else if (values.password.length < 8) {
    setFieldError("password", "Password must be at least 8 characters");
    hasError = true;
  }
  if (!values.confirmPassword) {
    setFieldError("confirmPassword", "Please confirm your password");
    hasError = true;
  } else if (values.password !== values.confirmPassword) {
    setFieldError("confirmPassword", "Passwords do not match");
    hasError = true;
  }
  if (hasError) return;

  const btn = document.getElementById("register-btn");
  btn.disabled = true;
  btn.textContent = "Creating account...";
  try {
    await api.post("/api/auth/register", {
      name: values.name,
      email: values.email,
      phone: `+91${values.phone}`,
      password: values.password,
    });
    showMessage("success", "Account created! Sending verification OTP...");
    await api.post("/api/auth/email/send-otp", { identifier: values.email });
    sessionStorage.setItem("verify_email", values.email);
    window.location.href = "/verify-email.html";
  } catch (err) {
    showMessage("error", err.message);
  } finally {
    btn.disabled = false;
    btn.textContent = "Create Account";
  }
});
