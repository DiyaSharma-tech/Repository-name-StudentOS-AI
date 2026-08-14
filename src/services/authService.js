const bcrypt = require("bcryptjs");
const userRepository = require("../repositories/userRepository");
const { validateRegistration, normalizePhone } = require("../utils/validators");
const { ApiError } = require("../utils/errors");

function isDuplicateKeyError(err) {
  return err && err.code === "ER_DUP_ENTRY";
}

async function register({ name, email, phone, password, confirmPassword }) {
  const errors = validateRegistration({ name, email, phone, password, confirmPassword });
  if (Object.keys(errors).length > 0) {
    throw new ApiError(400, "Validation failed", errors);
  }

  const normalizedEmail = String(email).trim().toLowerCase();
  const normalizedPhone = normalizePhone(phone);

  const existingEmail = await userRepository.findByEmail(normalizedEmail);
  if (existingEmail) {
    throw new ApiError(409, "An account with this email already exists");
  }

  const existingPhone = await userRepository.findByPhone(normalizedPhone);
  if (existingPhone) {
    throw new ApiError(409, "An account with this phone number already exists");
  }

  const passwordHash = await bcrypt.hash(String(password), 10);

  let userId;
  try {
    userId = await userRepository.create({
      name: String(name).trim(),
      email: normalizedEmail,
      phone: normalizedPhone,
      passwordHash,
    });
  } catch (err) {
    if (isDuplicateKeyError(err)) {
      throw new ApiError(409, "An account with this email or phone number already exists");
    }
    throw err;
  }

  return {
    id: userId,
    name: String(name).trim(),
    email: normalizedEmail,
    phone: normalizedPhone,
    role: "STUDENT",
    emailVerified: false,
    phoneVerified: false,
  };
}

module.exports = { register };