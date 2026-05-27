import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
  plugins: [react()],
  server: {
    port: 3000,
    proxy: {
      // Backend runs with context-path /api
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      // Images statiques (uploads)
      '/uploads': {
        target: 'http://localhost:8080/api',
        changeOrigin: true,
      },
      // WebSocket
      '/api/ws': {
        target: 'http://localhost:8080',
        ws: true,
      },
    },
  }
})