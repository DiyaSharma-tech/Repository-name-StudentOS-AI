const base = (process.argv[2] || "http://localhost:8081").replace(/\/$/, "");

async function check(name, path, expected, options = {}) {
  const response = await fetch(base + path, options);
  if (response.status !== expected) {
    throw new Error(`${name}: expected ${expected}, received ${response.status}`);
  }
  return response;
}

const health = await check("health", "/actuator/health", 200);
const healthBody = await health.json();
if (healthBody.status !== "UP") throw new Error(`health: expected UP, received ${healthBody.status}`);

const protectedResponse = await check("missing JWT", "/api/auth/me", 401);
const invalidResponse = await check("invalid JWT", "/api/auth/me", 401, {
  headers: { Authorization: "Bearer invalid-token" }
});

for (const response of [protectedResponse, invalidResponse]) {
  if (response.headers.get("x-content-type-options") !== "nosniff") {
    throw new Error("security headers: X-Content-Type-Options missing");
  }
  const body = await response.json();
  if (body.success !== false || !body.timestamp || body.error !== "UNAUTHORIZED") {
    throw new Error("error contract: invalid 401 response");
  }
}

const origin = "https://not-allowed.example";
const cors = await fetch(base + "/api/auth/login", {
  method: "OPTIONS",
  headers: {
    Origin: origin,
    "Access-Control-Request-Method": "POST"
  }
});
if (cors.headers.get("access-control-allow-origin") === origin) {
  throw new Error("CORS: unknown origin was allowed");
}

console.log("PASS health, JWT rejection, error envelope, security headers, and CORS rejection");
