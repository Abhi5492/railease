import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'

// Vite = the dev server + build tool. `npm run dev` starts a fast dev server
// with hot-reload on port 5173 (the port we allowed in the backend's CORS config).
// The Tailwind plugin compiles utility classes on the fly.
export default defineConfig({
  plugins: [react(), tailwindcss()],
  server: {
    port: 5173,
  },
  build: {
    rollupOptions: {
      output: {
        // Separate long-lived vendor code so it stays cached between deploys.
        manualChunks: {
          react: ['react', 'react-dom', 'react-router-dom'],
          motion: ['motion'],
          data: ['@tanstack/react-query', 'date-fns'],
        },
      },
    },
  },
})
