import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  server: {
    // Dev only: forward API calls to the Spring Boot backend so the browser sees one origin.
    proxy: {
      '/api': 'http://localhost:8080',
    },
  },
})
