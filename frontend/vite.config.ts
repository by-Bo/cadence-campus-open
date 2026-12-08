import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig(({ mode }) => ({
  base: mode === 'tomcat' ? './' : '/',
  plugins: [vue()],
  server: {
    proxy: { '/api': { target: process.env.CAMPUS_API_TARGET || 'http://127.0.0.1:8081', changeOrigin: true } },
  },
}))
