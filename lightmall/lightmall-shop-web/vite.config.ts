import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { resolve } from 'path'

export default defineConfig({
  plugins: [vue()],
  resolve: { alias: { '@': resolve(__dirname, 'src') } },
  server: {
    port: 5174,
    host: '0.0.0.0',
    proxy: {
      '/api/v1/user':     { target: 'http://localhost:8081', changeOrigin: true },
      '/api/v1/product':  { target: 'http://localhost:8082', changeOrigin: true },
      '/api/v1/shop':     { target: 'http://localhost:8083', changeOrigin: true },
      '/api/v1/order':    { target: 'http://localhost:8083', changeOrigin: true },
      '/api/v1/admin':    { target: 'http://localhost:8082', changeOrigin: true },
    },
  },
})
