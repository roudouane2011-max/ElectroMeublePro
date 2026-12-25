/* LibrairiePro - API helper */

const TOKEN_KEY = "librairiepro.token";
const USER_KEY  = "librairiepro.user";

const Auth = {
  getToken() {
    return localStorage.getItem(TOKEN_KEY);
  },
  setToken(token) {
    localStorage.setItem(TOKEN_KEY, token);
  },
  getUser() {
    const raw = localStorage.getItem(USER_KEY);
    return raw ? JSON.parse(raw) : null;
  },
  setUser(user) {
    localStorage.setItem(USER_KEY, JSON.stringify(user));
  },
  clear() {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
  },
  isLoggedIn() {
    return !!this.getToken();
  },
  logout() {
    this.clear();
    window.location.href = "/login.html";
  }
};

async function apiFetch(path, options = {}) {
  const headers = options.headers || {};
  headers["Content-Type"] = headers["Content-Type"] || "application/json";

  const token = Auth.getToken();
  if (token) headers["Authorization"] = "Bearer " + token;

  const response = await fetch(path, { ...options, headers });

  if (response.status === 401) {
    Auth.clear();
    if (!window.location.pathname.endsWith("login.html")) {
      window.location.href = "/login.html";
    }
    throw new Error("Unauthorized");
  }

  const contentType = response.headers.get("content-type") || "";
  const body = contentType.includes("application/json")
    ? await response.json()
    : await response.text();

  if (!response.ok) {
    const message = (body && body.message) || body || ("HTTP " + response.status);
    throw new Error(message);
  }
  return body;
}

const Api = {
  get:   (path)       => apiFetch(path),
  post:  (path, body) => apiFetch(path, { method: "POST",   body: JSON.stringify(body) }),
  put:   (path, body) => apiFetch(path, { method: "PUT",    body: JSON.stringify(body) }),
  patch: (path, body) => apiFetch(path, { method: "PATCH",  body: JSON.stringify(body) }),
  del:   (path)       => apiFetch(path, { method: "DELETE" })
};
