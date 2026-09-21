import axios from 'axios';
import type { FileItem } from '../types';

// 同端口同源，无需配置 baseURL 与跨域
const http = axios.create({ baseURL: '/' });

/** 查询文件列表：keyword 为空时按目录层级浏览，非空时递归搜索 */
export function listFiles(prefix?: string, keyword?: string): Promise<FileItem[]> {
    return http.get<FileItem[]>('/api/files', { params: { prefix, keyword } }).then(res => res.data);
}

/** 上传文件到指定前缀目录，带进度回调 */
export function uploadFile(file: File, prefix: string, onProgress?: (percent: number) => void): Promise<string> {
    const formData = new FormData();
    formData.append('file', file);
    return http.post<string>('/api/files/upload', formData, {
        params: { prefix },
        onUploadProgress: e => {
            if (onProgress && e.total) {
                onProgress(Math.round((e.loaded / e.total) * 100));
            }
        }
    }).then(res => res.data);
}

/** 删除文件或文件夹（key 以 / 结尾时后端递归删除） */
export function deleteFile(key: string): Promise<string> {
    return http.delete<string>('/api/files', { params: { key } }).then(res => res.data);
}

/** 预览 URL（key 必须 encodeURIComponent） */
export function getPreviewUrl(key: string): string {
    return '/api/files/preview?key=' + encodeURIComponent(key);
}

/** 下载 URL */
export function getDownloadUrl(key: string): string {
    return '/api/files/download?key=' + encodeURIComponent(key);
}
