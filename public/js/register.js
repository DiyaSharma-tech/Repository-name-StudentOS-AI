const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const INDIAN_PHONE_REGEX = /^(\+91|91|0)?[6-9]\d{9}$/;
const INTERNATIONAL_PHONE_REGEX = /^\+[1-9]\d{1,14}$/;

const form = document.getElementById("register-form");
const submitBtn = document.getElementById("submit-btn");
const formMessage = document.getElementById("form-message");

const fields = {
  name: document.getElementById("name"),
  email: document.getElementById("email"),
  phone: document.getElementById("phone"),
  password: document.getElementById("password"),
  confirmPassword: document.getElementById("confirmPassword"),
};

function isPhoneValid(phone) {
  return INDIAN_PHONE_REGEX.test(phone) || INTERNATIONAL_PHONE_REGEX.test(phone);
}

function validate(values) {
  const errors = {};

  if (!values.name.trim()) {
    errors.name = "Full name is required";
  } else if (values.name.trim().length < 2) {
    errors.name = "Full name must be at least 2 characters";
  }

  if (!values.email.trim()) {
    errors.email = "Email address is required";
  } else if (!EMAIL_REGEX.test(values.email.trim())) {
    errors.email = "Enter a valid email address";
  }

  if (!values.phone.trim()) {
    errors.phone = "Phone number is required";
  } else if (!isPhoneValid(values.phone.trim())) {
    errors.phone =
      "Enter a valid Indian mobile (e.g. +919876543210) or international number (e.g. +14155552671)";
  }

  if (!values.password) {
    errors.password = "Password is required";
  } else if (values.password.length < 8) {
    errors.password = "Password must be at least 8 characters";
  }

  if (!values.confirmPassword) {
    errors.confirmPassword = "Please confirm your password";
  } else if (values.password !== values.confirmPassword) {
    errors.confirmPassword = "Passwords do not match";
  }

  return errors;
}

function clearErrors() {
  Object.keys(fields).forEach((name) => {
    fields[name].classList.remove("field-invalid");
    const errorEl = document.getElementById(`${name}-error`);
    errorEl.textContent = "";
    errorEl.classList.remove("visible");
  });
}

function showErrors(errors) {
  Object.keys(errors).forEach((name) => {
    const input = fields[name];
    const errorEl = document.getElementById(`${name}-error`);
    if (input && errorEl) {
      input.classList.add("field-invalid");
      errorEl.textContent = errors[name];
      errorEl.classList.add("visible");
    }
  });
}

function showMessage(type, text) {
  formMessage.textContent = text;
  formMessage.className = `form-message ${type}`;
}

form.addEventListener("submit", async (e) => {
  e.preventDefault();
  clearErrors();
  showMessage("", "");

  const values = {
    name: fields.name.value,
    email: fields.email.value,
    phone: fields.phone.value,
    password: fields.password.value,
    confirmPassword: fields.confirmPassword.value,
  };

  const errors = validate(values);
  if (Object.keys(errors).length > 0) {
    showErrors(errors);
    return;
  }

  submitBtn.disabled = true;
  submitBtn.textContent = "Creating account...";

  try {
    const res = await fetch("/api/auth/register", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(values),
    });

    const data = await res.json();

    if (!res.ok) {
      if (data.errors) showErrors(data.errors);
      showMessage("error", data.message || "Registration failed. Please try again.");
      return;
    }

    showMessage("success", data.message || "Account created successfully!");
    form.reset();
  } catch (err) {
    showMessage("error", "Network error. Please check your connection and try again.");
  } finally {
    submitBtn.disabled = false;
    submitBtn.textContent = "Create Account";
  }
});