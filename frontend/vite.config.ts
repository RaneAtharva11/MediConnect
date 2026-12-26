import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";
import tailwind from "@tailwindcss/vite";

const target = process.env.MEDICONNECT_BACKEND || "http://127.0.0.1:8081";
const proxy = { "/api": { target }, "/ws": { target, ws: true } };
export default defineConfig({
  plugins: [react(), tailwind()],
  server: { port: 5173, strictPort: true, proxy },
  preview: { proxy },
});
