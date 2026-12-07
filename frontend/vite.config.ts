import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// Minimal typing for the one Node global this file reads (no @types/node in this project).
declare const process: { env: Record<string, string | undefined> };

const backendUrl = process.env.BACKEND_URL ?? 'http://localhost:8081';

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api': backendUrl,
    },
  },
});
