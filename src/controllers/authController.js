const authService = require("../services/authService");

exports.register = async (req, res, next) => {
  try {
    const user = await authService.register(req.body);
    res.status(201).json({
      success: true,
      message: "Registration successful",
      user,
    });
  } catch (err) {
    next(err);
  }
};