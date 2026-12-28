import axios, { type AxiosError, type AxiosRequestConfig } from "axios";
import { showFailToast } from "vant";
import type { ApiResponse } from "./types";

export const TOKEN_KEY = "mylabflow_h5_token";
export const USER_KEY = "mylabflow_h5_user";

const client = axios.create({
  baseURL: "/api",
  timeout: 15000,
});

client.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY);
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

client.interceptors.response.use(
  (response) => response,
  (error: AxiosError<ApiResponse<unknown>>) => {
    const status = error.response?.status;
    const message =
      error.response?.data?.message ||
      (error.code === "ECONNABORTED" ? "请求超时，请检查网络" : "网络异常，请确认后端服务已启动");

    if (status === 401 && localStorage.getItem(TOKEN_KEY)) {
      localStorage.removeItem(TOKEN_KEY);
      localStorage.removeItem(USER_KEY);
      if (!window.location.pathname.endsWith("/login")) {
        window.location.replace("/h5/login");
      }
    }
    showFailToast(message);
    return Promise.reject(new Error(message));
  },
);

async function request<T>(config: AxiosRequestConfig): Promise<T> {
  const response = await client.request<ApiResponse<T>>(config);
  return response.data.data;
}

export { client, request };