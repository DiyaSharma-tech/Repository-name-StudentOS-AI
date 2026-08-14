const auth = {
  async login(email, password) {
    const data = await api.post("/api/auth/login", { email, password });
    api.setToken(data.data.accessToken);
    return data.data.user;
  },
  async loginWithPhoneOtp(phone, code) {
    const data = await api.post("/api/auth/phone/verify-login-otp", {
      identifier: phone,
      code,
    });
    api.setToken(data.data.accessToken);
    return data.data.user;
  },
  async loginWithEmailOtp(email, code) {
    const data = await api.post("/api/auth/email/verify-login-otp", {
      identifier: email,
      code,
    });
    api.setToken(data.data.accessToken);
    return data.data.user;
  },
  async refreshToken() {
    try {
      const res = await fetch(api.getBaseUrl() + "/api/auth/refresh", { method: "POST" });
      if (!res.ok) return false;
      const data = await res.json();
      if (data && data.data && data.data.accessToken) {
        api.setToken(data.data.accessToken);
        return true;
      }
      return false;
    } catch {
      return false;
    }
  },
  async getCurrentUser() {
    const data = await api.get("/api/auth/me");
    return data.data;
  },
  isAuthenticated() {
    return !!api.getToken();
  },
  async logout() {
    try {
      await api.post("/api/auth/logout", {});
    } catch {
      /* ignore: clear local state regardless */
    }
    api.clearToken();
    this.redirectToLogin();
  },
  requireAuthentication() {
    if (!this.isAuthenticated()) {
      this.redirectToLogin();
      return false;
    }
    return true;
  },
  redirectToLogin() {
    if (!window.location.pathname.endsWith("login.html")) {
      window.location.href = "/login.html";
    }
  },
};
