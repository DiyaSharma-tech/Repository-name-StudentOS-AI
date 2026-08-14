require("dotenv").config();
const app = require("./src/app");
const pool = require("./src/config/db");

const PORT = Number(process.env.PORT) || 3000;

async function start() {
  try {
    await pool.query("SELECT 1");
    console.log("[DB] MySQL connection successful");
  } catch (err) {
    console.error("[DB] MySQL connection failed:", err.message);
    process.exit(1);
  }

  app.listen(PORT, () => {
    console.log(`[Server] StudentOS-AI running at http://localhost:${PORT}`);
  });
}

start();