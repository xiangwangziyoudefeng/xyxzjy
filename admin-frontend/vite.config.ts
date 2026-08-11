import { fileURLToPath, URL } from 'node:url'
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  build: {
    rollupOptions: {
      output: {
        manualChunks(id) {
          if (id.includes('node_modules')) {
            if (/node_modules[\\/](@vue|vue|vue-router|pinia)[\\/]/.test(id)) return 'vue-vendor'
            if (/node_modules[\\/](element-plus|@element-plus|@vueuse|@floating-ui|lodash)/.test(id)) return 'element-plus'
            if (id.includes('node_modules/echarts') || id.includes('node_modules\\echarts') || id.includes('node_modules/zrender') || id.includes('node_modules\\zrender')) return 'echarts'
            if (/node_modules[\\/]axios[\\/]/.test(id)) return 'business-vendor'
            return 'vendor'
          }
          if (/src[\\/](api|stores|types|utils)[\\/]/.test(id)) return 'business-core'
        },
      },
    },
  },
  resolve: { alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) } },
  server: {
    port: 5174,
    strictPort: true,
    proxy: {
      '/api': { target: 'http://localhost:8080', changeOrigin: true },
      '/storage': {
        target: 'http://localhost:9000',
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/storage/, ''),
      },
    },
  },
})
