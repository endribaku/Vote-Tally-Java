import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// Run the React dev server on :5173 and proxy /api/* to Spring Boot on :8080.
// Keeps the browser's same-origin model intact during development.
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
});
