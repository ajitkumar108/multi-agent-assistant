import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// Port 5173 is whitelisted by the backend's CORS config (app.cors.allowed-origins).
export default defineConfig({
  plugins: [react()],
  server: { port: 5173, strictPort: true },
});
