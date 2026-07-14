import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { resolve } from 'path'

export default defineConfig({
  plugins: [vue()],
  resolve: { alias: { '@': resolve(__dirname, 'src') } },
  server: {
    port: 5175,
    host: '0.0.0.0',
    proxy: {
      '/api/v1/admin/product': { target: 'http://localhost:8082', changeOrigin: true },
      '/api/v1/system':        { target: 'http://localhost:8082', changeOrigin: true },
      '/api/v1/admin':         { target: 'http://localhost:8081', changeOrigin: true },
      '/api/v1/user':          { target: 'http://localhost:8081', changeOrigin: true },
      '/api/v1/product':       { target: 'http://localhost:8082', changeOrigin: true },
      '/api/v1/order':         { target: 'http://localhost:8083', changeOrigin: true },
      '/api/v1/cart':          { target: 'http://localhost:8083', changeOrigin: true },
      '/api/v1/seckill':       { target: 'http://localhost:8086', changeOrigin: true },
      '/api/v1/coupon':        { target: 'http://localhost:8085', changeOrigin: true },
      '/api/v1/payment':       { target: 'http://localhost:8084', changeOrigin: true },
    },
  },
})
