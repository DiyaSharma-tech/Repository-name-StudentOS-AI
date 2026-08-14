if (!auth.requireAuthentication()) {
  // redirected to login
} else {
  (async () => {
    try {
      const user = await auth.getCurrentUser();
      const ADMIN_ROLES = ["SUPER_ADMIN", "ADMIN", "MODERATOR", "PLACEMENT_ADMIN", "CONTENT_MODERATOR"];
      window.location.replace(ADMIN_ROLES.includes(user.role) ? "/admin.html" : "/dashboard.html");
    } catch (_) {
      auth.logout();
    }
  })();
}