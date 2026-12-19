import react from '@vitejs/plugin-react'
import { defineConfig, loadEnv } from 'vite'

export default defineConfig(({ mode }) => {
  const { BACKEND_URL = 'http://127.0.0.1:8080' } = loadEnv(mode, process.cwd(), '')
  const proxy = { '/api/': BACKEND_URL, '^/me$': BACKEND_URL, '^/health$': BACKEND_URL }

  return {
    plugins: [react()],
    server: { proxy },
    preview: { proxy },
  }
})
