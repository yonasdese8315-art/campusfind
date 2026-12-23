import vue from '@vitejs/plugin-vue'
import { defineConfig } from 'vite'

function noCacheLoginPage() {
  const applyHeaders = (server) => {
    server.middlewares.use((request, response, next) => {
      const path = request.url?.split('?')[0]
      if (request.method === 'GET' && path === '/login') {
        response.setHeader('Cache-Control', 'no-store')
        response.setHeader('Pragma', 'no-cache')
      }
      next()
    })
  }

  return {
    name: 'no-cache-login-page',
    configureServer: applyHeaders,
    configurePreviewServer: applyHeaders,
  }
}

// https://vite.dev/config/
export default defineConfig({
  plugins: [vue(), noCacheLoginPage()],
  server: {
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
})
