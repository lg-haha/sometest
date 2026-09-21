import { defineConfig } from 'vite';
import vue from '@vitejs/plugin-vue';

// 构建产物直接输出到 Spring Boot 的 target/classes/static，
// 由后端同端口服务（不前后端分离）
export default defineConfig({
    plugins: [vue()],
    base: '/',
    build: {
        outDir: '../target/classes/static',
        emptyOutDir: true
    },
    server: {
        // 仅本地 npm run dev 时代理 API 到后端
        proxy: {
            '/api': 'http://localhost:8071'
        }
    }
});