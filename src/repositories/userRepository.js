const pool = require("../config/db");

async function findByEmail(email) {
  const [rows] = await pool.query("SELECT * FROM users WHERE email = ?", [email]);
  return rows[0] || null;
}

async function findByPhone(phone) {
  const [rows] = await pool.query("SELECT * FROM users WHERE phone = ?", [phone]);
  return rows[0] || null;
}

async function create({ name, email, phone, passwordHash }) {
  const [result] = await pool.query(
    "INSERT INTO users (name, email, phone, password_hash) VALUES (?, ?, ?, ?)",
    [name, email, phone, passwordHash]
  );
  return result.insertId;
}

module.exports = { findByEmail, findByPhone, create };