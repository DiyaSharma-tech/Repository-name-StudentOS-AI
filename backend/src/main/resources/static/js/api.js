const API_BASE = "";

const TOKEN_KEY = "access_token";

const api = {
  getToken() {
    return localStorage.getItem(TOKEN_KEY);
  },
  setToken(token) {
    if (token) localStorage.setItem(TOKEN_KEY, token);
  },
  clearToken() {
    localStorage.removeItem(TOKEN_KEY);
  },
  getBaseUrl() {
    return API_BASE;
  },
  async request(path, { method = "GET", body, retried = false } = {}) {
    const headers = {};
    if (body) headers["Content-Type"] = "application/json";
    const token = this.getToken();
    if (token) headers["Authorization"] = `Bearer ${token}`;

    let res;
    try {
      res = await fetch(API_BASE + path, {
        method,
        headers,
        body: body ? JSON.stringify(body) : undefined,
      });
    } catch (err) {
      throw new Error("Network error. Please check your connection and try again.");
    }

    if (res.status === 401 && !retried) {
      const refreshed = await auth.refreshToken();
      if (refreshed) {
        return this.request(path, { method, body, retried: true });
      }
      auth.redirectToLogin();
      throw new Error("Session expired. Please log in again.");
    }

    let data = null;
    try {
      data = await res.json();
    } catch {
      /* non-JSON response */
    }

    if (!res.ok) {
      throw new Error((data && data.message) || `Request failed (${res.status})`);
    }
    return data;
  },
  get(path) {
    return this.request(path);
  },
  post(path, body) {
    return this.request(path, { method: "POST", body });
  },
  put(path, body) {
    return this.request(path, { method: "PUT", body });
  },
  patch(path, body) {
    return this.request(path, { method: "PATCH", body });
  },
  delete(path) {
    return this.request(path, { method: "DELETE" });
  },
};
