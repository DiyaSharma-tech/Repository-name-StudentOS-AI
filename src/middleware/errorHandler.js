const { ApiError } = require("../utils/errors");

function notFound(req, res) {
  res.status(404).json({ success: false, message: "Route not found" });
}

function errorHandler(err, req, res, next) {
  if (err instanceof ApiError) {
    return res.status(err.status).json({
      success: false,
      message: err.message,
      errors: err.errors,
    });
  }

  if (req.path.startsWith("/api") && err.type === "entity.parse.failed") {
    return res.status(400).json({ success: false, message: "Invalid JSON body" });
  }

  if (err instanceof SyntaxError && req.path.startsWith("/api")) {
    return res.status(400).json({ success: false, message: "Invalid JSON body" });
  }

  console.error("[Error]", err);
  res.status(500).json({ success: false, message: "Internal server error" });
}

module.exports = { notFound, errorHandler };