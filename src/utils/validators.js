const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const INDIAN_PHONE_REGEX = /^(\+91|91|0)?[6-9]\d{9}$/;
const INTERNATIONAL_PHONE_REGEX = /^\+[1-9]\d{1,14}$/;

function isPhoneValid(phone) {
  return INDIAN_PHONE_REGEX.test(phone) || INTERNATIONAL_PHONE_REGEX.test(phone);
}

function normalizePhone(raw) {
  const phone = String(raw).trim();
  if (phone.startsWith("+")) return phone;
  return "+91" + phone.replace(/^(91|0)/, "");
}

function validateRegistration({ name, email, phone, password, confirmPassword }) {
  const errors = {};

  if (!name || !String(name).trim()) {
    errors.name = "Full name is required";
  } else if (String(name).trim().length < 2) {
    errors.name = "Full name must be at least 2 characters";
  }

  if (!email || !String(email).trim()) {
    errors.email = "Email address is required";
  } else if (!EMAIL_REGEX.test(String(email).trim())) {
    errors.email = "Enter a valid email address";
  }

  if (!phone || !String(phone).trim()) {
    errors.phone = "Phone number is required";
  } else if (!isPhoneValid(String(phone).trim())) {
    errors.phone =
      "Enter a valid Indian mobile (e.g. +919876543210) or international number (E.164, e.g. +14155552671)";
  }

  if (!password) {
    errors.password = "Password is required";
  } else if (String(password).length < 8) {
    errors.password = "Password must be at least 8 characters";
  }

  if (!confirmPassword) {
    errors.confirmPassword = "Please confirm your password";
  } else if (password !== confirmPassword) {
    errors.confirmPassword = "Passwords do not match";
  }

  return errors;
}

module.exports = {
  EMAIL_REGEX,
  INDIAN_PHONE_REGEX,
  INTERNATIONAL_PHONE_REGEX,
  isPhoneValid,
  normalizePhone,
  validateRegistration,
};