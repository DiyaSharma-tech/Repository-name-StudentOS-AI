const form = document.getElementById("forgot-form");
const identifierInput = document.getElementById("identifier");
const identifierError = document.getElementById("identifier-error");
const resultBox = document.getElementById("reset-result");
const resultMessage = document.getElementById("result-message");
const tokenBox = document.getElementById("token-box");
const tokenDisplay = document.getElementById("reset-token-display");
const formMessage = document.getElementById("form-message");

form.addEventListener("submit", async (e) => {
  e.preventDefault();
  identifierError.textContent = "";
  formMessage.textContent = "";

  const identifier = identifierInput.value.trim();
  if (!identifier) {
    identifierError.textContent = "Please enter your registered email or phone number";
    return;
  }

  try {
    const res = await api.post("/api/auth/forgot-password", { identifier });
    resultBox.style.display = "block";
    resultMessage.textContent = "Password reset request received. If the account exists, your reset token has been issued.";
    
    if (res.data && res.data.length > 20) {
      tokenBox.style.display = "block";
      tokenDisplay.textContent = res.data;
      sessionStorage.setItem("pending_reset_token", res.data);
    }
  } catch (err) {
    formMessage.textContent = err.message || "Failed to process request";
    formMessage.className = "form-message error";
  }
});
