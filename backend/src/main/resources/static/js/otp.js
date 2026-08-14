const otpInputs = document.querySelectorAll(".otp-input");
const verifyBtn = document.getElementById("verify-btn");
const resendBtn = document.getElementById("resend-btn");
const countdownEl = document.getElementById("countdown");
const otpError = document.getElementById("otp-error");
const formMessage = document.getElementById("form-message");

let pageType = "email";
let countdownTimer = null;

function showMessage(type, text) {
  formMessage.textContent = text;
  formMessage.className = `form-message ${type}`;
}

function setOtpError(message) {
  otpError.textContent = message || "";
  otpError.style.display = message ? "block" : "none";
}

function getIdentifier() {
  if (pageType === "email") {
    return sessionStorage.getItem("verify_email") || "";
  }
  return sessionStorage.getItem("verify_phone") || "";
}

function collectOtp() {
  return Array.from(otpInputs).map((i) => i.value).join("");
}

function clearOtp() {
  otpInputs.forEach((i) => (i.value = ""));
  otpInputs[0].focus();
}

function startCountdown() {
  let remaining = 60;
  clearInterval(countdownTimer);
  resendBtn.disabled = true;
  countdownEl.textContent = `You can request a new OTP in ${remaining}s`;
  countdownTimer = setInterval(() => {
    remaining -= 1;
    if (remaining <= 0) {
      clearInterval(countdownTimer);
      countdownEl.textContent = "";
      resendBtn.disabled = false;
      return;
    }
    countdownEl.textContent = `You can request a new OTP in ${remaining}s`;
  }, 1000);
}

async function sendOtp() {
  const identifier = getIdentifier();
  if (!identifier) {
    showMessage("error", "No pending verification found. Please register first.");
    return null;
  }
  try {
    const path =
      pageType === "email"
        ? "/api/auth/email/send-otp"
        : "/api/auth/phone/send-otp";
    const data = await api.post(path, { identifier });
    showMessage("info", "OTP sent. (Dev mode: " + (data.data.devOtp || "check server console") + ")");
    startCountdown();
    return identifier;
  } catch (err) {
    showMessage("error", err.message);
    return null;
  }
}

async function verifyOtp() {
  const identifier = getIdentifier();
  const code = collectOtp();
  setOtpError("");

  if (!/^\d{6}$/.test(code)) {
    setOtpError("Enter the complete 6-digit OTP");
    return;
  }

  verifyBtn.disabled = true;
  verifyBtn.textContent = "Verifying...";
  try {
    const path =
      pageType === "email"
        ? "/api/auth/email/verify-otp"
        : "/api/auth/phone/verify-otp";
    await api.post(path, { identifier, code });
    clearInterval(countdownTimer);
    resendBtn.disabled = true;
    showMessage("success", "Verification successful!");

    if (pageType === "email") {
      setTimeout(() => {
        sessionStorage.removeItem("verify_email");
        sessionStorage.setItem("verify_phone", sessionStorage.getItem("verify_phone") || promptPhoneOrSkip());
        window.location.href = "/verify-phone.html";
      }, 1200);
    } else {
      setTimeout(() => {
        sessionStorage.removeItem("verify_phone");
        window.location.href = "/login.html";
      }, 1200);
    }
  } catch (err) {
    setOtpError(err.message);
    clearOtp();
  } finally {
    verifyBtn.disabled = false;
    verifyBtn.textContent = "Verify";
  }
}

function promptPhoneOrSkip() {
  return window.prompt("Enter your phone number (E.164) to verify, or leave empty to skip:") || "";
}

function initOtpPage(type) {
  pageType = type;

  const identifierEl = document.getElementById("identifier");
  const identifier = getIdentifier();
  identifierEl.textContent = identifier || "(not set)";

  otpInputs.forEach((input, index) => {
    input.addEventListener("input", () => {
      input.value = input.value.replace(/\D/g, "");
      if (input.value && index < otpInputs.length - 1) otpInputs[index + 1].focus();
      if (collectOtp().length === 6) verifyOtp();
    });
    input.addEventListener("keydown", (e) => {
      if (e.key === "Backspace" && !input.value && index > 0) otpInputs[index - 1].focus();
    });
  });

  verifyBtn.addEventListener("click", verifyOtp);
  resendBtn.addEventListener("click", sendOtp);

  if (identifier) {
    sendOtp();
  } else {
    showMessage("error", "No pending verification found. Please register first.");
  }
}