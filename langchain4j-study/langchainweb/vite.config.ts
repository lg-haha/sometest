import vue from '@vitejs/plugin-vue'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [vue()],
  base: '/',
  build: {
    outDir: '../target/classes/static',   // ★ 脚手架默认是 dist，必须改成这里
    emptyOutDir: true                     // ★ outDir 在工程目录外时 Vite 会警告，加这个明确清空
  },
  server: {
    proxy: { '/api': 'http://localhost:9311' }   // dev 模式代理到后端（按需）
  }
});
