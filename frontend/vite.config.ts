import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// Vite = the dev server + build tool. `npm run dev` starts a fast dev server
// with hot-reload on port 5173 (the port we allowed in the backend's CORS config).
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
  },
})
