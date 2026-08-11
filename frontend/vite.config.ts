import { fileURLToPath, URL } from 'node:url'

import vue from '@vitejs/plugin-vue'
import { defineConfig } from 'vite'

export default defineConfig(({ command }) => ({
  base: command === 'build' ? '/campus-market/' : '/',
  plugins: [vue()],
  build: {
    rollupOptions: {
      output: {
        manualChunks(id) {
          if (id.includes('node_modules')) {
            if (/node_modules[\\/](@vue|vue|vue-router|pinia)[\\/]/.test(id)) return 'vue-vendor'
            if (/node_modules[\\/](element-plus|@element-plus|@vueuse|@floating-ui|lodash)/.test(id)) return 'element-plus'
            if (/node_modules[\\/](@stomp|axios)[\\/]/.test(id)) return 'business-vendor'
            return 'vendor'
          }
          if (/src[\\/](api|stores|types|utils)[\\/]/.test(id)) return 'business-core'
        },
      },
    },
  },
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  server: {
    port: 5173,
    strictPort: true,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
        ws: true,
      },
      '/storage': {
        target: 'http://localhost:9000',
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/storage/, ''),
      },
    },
  },
}))
