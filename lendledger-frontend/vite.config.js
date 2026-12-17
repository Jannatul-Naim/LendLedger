import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// Vite config: React plugin + dev server on port 5173
// (the backend's CORS setting allows exactly this origin).
export default defineConfig({
  plugins: [react()],
  // sockjs-client was written for Node and uses the Node variable "global";
  // in the browser that object is called "globalThis".
  define: {
    global: 'globalThis',
  },
  server: {
    port: 5173,
    strictPort: true,
  },
});
