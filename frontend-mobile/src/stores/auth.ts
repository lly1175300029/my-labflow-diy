import { reactive } from "vue";
import { TOKEN_KEY, USER_KEY } from "@/api/http";
import type { LoginResult, UserInfo } from "@/api/types";

function readUser(): UserInfo | null {
  try {
    const raw = localStorage.getItem(USER_KEY);
    return raw ? (JSON.parse(raw) as UserInfo) : null;
  } catch {
    return null;
  }
}

export const auth = reactive({
  token: localStorage.getItem(TOKEN_KEY) || "",
  user: readUser(),
});

export function setAuth(result: LoginResult) {
  auth.token = result.token;
  auth.user = result.user;
  localStorage.setItem(TOKEN_KEY, result.token);
  localStorage.setItem(USER_KEY, JSON.stringify(result.user));
}

export function clearAuth() {
  auth.token = "";
  auth.user = null;
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(USER_KEY);
}

export function setUser(user: UserInfo) {
  auth.user = user;
  localStorage.setItem(USER_KEY, JSON.stringify(user));
}