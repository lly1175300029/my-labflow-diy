import { fileURLToPath, URL } from "node:url";
import vue from "@vitejs/plugin-vue";
import { defineConfig } from "vite";

const proxy = {
  "/api": {
    target: "http://127.0.0.1:8081",
    changeOrigin: true,
  },
};

export default defineConfig({
  base: "/h5/",
  plugins: [vue()],
  resolve: {
    alias: {
      "@": fileURLToPath(new URL("./src", import.meta.url)),
    },
  },
  server: {
    host: "127.0.0.1",
    port: 5176,
    proxy,
  },
  preview: {
    host: "127.0.0.1",
    port: 5176,
    proxy,
  },
});