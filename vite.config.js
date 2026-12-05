import { defineConfig, loadEnv } from 'vite'
import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  // Same-origin proxy also works through the Web tunnel on an iPhone.
  // The default target is the Flask address supplied in openapi.yml.
  const proxy = {
    '/api/v1': { target: env.API_PROXY_TARGET || 'http://localhost:5000', changeOrigin: true },
    '/liveness-api': {
      target: env.LIVENESS_PROXY_TARGET || 'http://127.0.0.1:8000', changeOrigin: true,
      rewrite: path => path.replace(/^\/liveness-api/, '') || '/',
      configure(proxy) {
        proxy.on('error', (_error, _request, response) => {
          if (!response || !('writeHead' in response) || response.headersSent || response.writableEnded) return
          response.writeHead(502, { 'Content-Type': 'application/json; charset=utf-8' })
          response.end(JSON.stringify({ detail: 'Không kết nối được dịch vụ liveness. Hãy khởi động MiniVision (mặc định cổng 8000) rồi xác thực lại.' }))
        })
      },
    },
  }
  return {
    publicDir: 'frontend/public',
    plugins: [react(), tailwindcss()],
    optimizeDeps: { entries: ['index.html'] },
    server: {
      allowedHosts: ['.trycloudflare.com'],
      proxy,
      watch: {
        ignored: ['**/ai/**', '**/backend/**', '**/graphify-out/**', '**/backups/**', '**/test-results/**'],
      },
    },
    preview: { allowedHosts: ['.trycloudflare.com'], proxy },
  }
})
