<template>
    <div class="page">
        <h2 class="title">RustFS 文件管理</h2>

        <!-- 工具栏：搜索 + 上传 + 刷新 -->
        <div class="toolbar">
            <el-input
                v-model="keyword"
                placeholder="输入文件名关键字搜索（递归全部目录）"
                clearable
                class="search-input"
                @keyup.enter="loadFiles"
                @clear="loadFiles"
            />
            <el-button type="primary" :icon="Search" @click="loadFiles">搜索</el-button>
            <el-upload
                :show-file-list="false"
                :http-request="handleUpload"
                :auto-upload="true"
            >
                <el-button type="success" :icon="UploadFilled">上传到当前目录</el-button>
            </el-upload>
            <el-button :icon="Refresh" @click="refresh">刷新</el-button>
        </div>

        <!-- 面包屑导航（搜索模式下隐藏） -->
        <el-breadcrumb v-if="!isSearchMode" separator="/" class="breadcrumb">
            <el-breadcrumb-item>
                <el-link :underline="false" @click="goTo('')">根目录</el-link>
            </el-breadcrumb-item>
            <el-breadcrumb-item v-for="(seg, i) in prefixSegments" :key="seg.path">
                <el-link
                    :underline="false"
                    :type="i === prefixSegments.length - 1 ? 'primary' : 'info'"
                    @click="goTo(seg.path)"
                >{{ seg.name }}</el-link>
            </el-breadcrumb-item>
        </el-breadcrumb>
        <el-alert
            v-else
            type="info"
            :closable="false"
            class="breadcrumb"
            :title="`搜索 &quot;${keyword}&quot; 的结果（递归全部目录）`"
        />

        <!-- 上传进度 -->
        <el-progress
            v-if="uploading"
            :percentage="uploadPercent"
            class="upload-progress"
        />

        <!-- 文件列表 -->
        <el-table v-loading="loading" :data="files" stripe class="file-table">
            <el-table-column label="名称" min-width="260" show-overflow-tooltip>
                <template #default="{ row }">
                    <span class="name-cell">
                        <el-icon v-if="row.type === 'DIR'" class="dir-icon"><Folder /></el-icon>
                        <el-icon v-else><Document /></el-icon>
                        <el-link
                            v-if="row.type === 'DIR'"
                            type="primary"
                            :underline="false"
                            @click="enterDir(row)"
                        >{{ row.name }}</el-link>
                        <span v-else>{{ row.name }}</span>
                    </span>
                </template>
            </el-table-column>
            <!-- 搜索模式下显示完整路径 -->
            <el-table-column v-if="isSearchMode" label="路径" min-width="220" show-overflow-tooltip>
                <template #default="{ row }">{{ row.key }}</template>
            </el-table-column>
            <el-table-column label="大小" width="120">
                <template #default="{ row }">{{ row.type === 'DIR' ? '-' : formatSize(row.size) }}</template>
            </el-table-column>
            <el-table-column label="修改时间" width="200">
                <template #default="{ row }">{{ formatTime(row.lastModified) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="240" fixed="right">
                <template #default="{ row }">
                    <template v-if="row.type === 'FILE'">
                        <el-button size="small" @click="openPreview(row)">预览</el-button>
                        <el-button size="small" type="primary" @click="download(row)">下载</el-button>
                    </template>
                    <el-popconfirm
                        :title="row.type === 'DIR' ? '删除文件夹将递归删除其下所有文件，确认？' : '确认删除该文件？'"
                        @confirm="remove(row)"
                    >
                        <template #reference>
                            <el-button size="small" type="danger">删除</el-button>
                        </template>
                    </el-popconfirm>
                </template>
            </el-table-column>
            <template #empty>
                <el-empty description="暂无文件" />
            </template>
        </el-table>

        <!-- 预览对话框 -->
        <el-dialog v-model="previewVisible" :title="previewFile?.name" width="70%" top="5vh">
            <div class="preview-body">
                <img v-if="previewKind === 'image'" :src="previewUrl" class="preview-image" alt="预览" />
                <video v-else-if="previewKind === 'video'" :src="previewUrl" controls class="preview-video" />
                <iframe v-else-if="previewKind === 'iframe'" :src="previewUrl" class="preview-iframe" />
                <el-result
                    v-else
                    icon="info"
                    title="该类型暂不支持在线预览"
                    sub-title="请下载后查看"
                />
            </div>
        </el-dialog>
    </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { ElMessage } from 'element-plus';
import { Document, Folder, Refresh, Search, UploadFilled } from '@element-plus/icons-vue';
import type { UploadRequestOptions } from 'element-plus';
import type { FileItem } from './types';
import { deleteFile, getDownloadUrl, getPreviewUrl, listFiles, uploadFile } from './api/file';

const files = ref<FileItem[]>([]);
const keyword = ref('');
/** 当前目录前缀（以 / 结尾，空串为根目录） */
const prefix = ref('');
const loading = ref(false);
const uploading = ref(false);
const uploadPercent = ref(0);

const previewVisible = ref(false);
const previewFile = ref<FileItem | null>(null);

const IMAGE_EXT = ['png', 'jpg', 'jpeg', 'gif', 'bmp', 'webp', 'svg'];
const VIDEO_EXT = ['mp4', 'webm', 'ogg'];
const IFRAME_EXT = ['pdf', 'txt', 'md', 'json', 'xml', 'html', 'log', 'csv'];

/** 是否处于搜索模式（有关键字时递归搜索，不显示层级） */
const isSearchMode = computed(() => !!keyword.value.trim());

/** 面包屑分段：由 prefix 拆成 [{name, path}] */
const prefixSegments = computed(() => {
    const segs = prefix.value.split('/').filter(Boolean);
    let path = '';
    return segs.map(name => {
        path += name + '/';
        return { name, path };
    });
});

/** 当前预览文件的展示方式 */
const previewKind = computed<'image' | 'video' | 'iframe' | 'none'>(() => {
    if (!previewFile.value) return 'none';
    const ext = previewFile.value.name.split('.').pop()?.toLowerCase() ?? '';
    if (IMAGE_EXT.includes(ext)) return 'image';
    if (VIDEO_EXT.includes(ext)) return 'video';
    if (IFRAME_EXT.includes(ext)) return 'iframe';
    return 'none';
});

const previewUrl = computed(() => (previewFile.value ? getPreviewUrl(previewFile.value.key) : ''));

/** 加载文件列表 */
async function loadFiles() {
    loading.value = true;
    try {
        const kw = keyword.value.trim();
        files.value = await listFiles(kw ? undefined : prefix.value, kw || undefined);
    } catch (e) {
        ElMessage.error('查询文件列表失败');
    } finally {
        loading.value = false;
    }
}

/** 刷新：清空搜索框，回到目录浏览模式重新加载当前目录 */
function refresh() {
    keyword.value = '';
    loadFiles();
}

/** 进入文件夹 */
function enterDir(row: FileItem) {
    keyword.value = '';
    prefix.value = row.key;
    loadFiles();
}

/** 面包屑跳转到指定目录 */
function goTo(path: string) {
    prefix.value = path;
    loadFiles();
}

/** 自定义上传（上传到当前目录） */
async function handleUpload(options: UploadRequestOptions) {
    uploading.value = true;
    uploadPercent.value = 0;
    try {
        await uploadFile(options.file, prefix.value, p => (uploadPercent.value = p));
        ElMessage.success('上传成功');
        await loadFiles();
    } catch (e) {
        ElMessage.error('上传失败');
    } finally {
        uploading.value = false;
    }
}

/** 下载：直接跳转 URL，由浏览器处理 Content-Disposition */
function download(row: FileItem) {
    window.location.href = getDownloadUrl(row.key);
}

/** 打开预览对话框 */
function openPreview(row: FileItem) {
    previewFile.value = row;
    previewVisible.value = true;
}

/** 删除文件或文件夹 */
async function remove(row: FileItem) {
    try {
        await deleteFile(row.key);
        ElMessage.success('删除成功');
        await loadFiles();
    } catch (e) {
        ElMessage.error('删除失败');
    }
}

/** 格式化文件大小 */
function formatSize(size: number | null): string {
    if (size == null) return '-';
    if (size < 1024) return size + ' B';
    if (size < 1024 * 1024) return (size / 1024).toFixed(1) + ' KB';
    if (size < 1024 * 1024 * 1024) return (size / 1024 / 1024).toFixed(1) + ' MB';
    return (size / 1024 / 1024 / 1024).toFixed(2) + ' GB';
}

/** 格式化时间 */
function formatTime(iso: string | null): string {
    return iso ? new Date(iso).toLocaleString() : '-';
}

onMounted(loadFiles);
</script>

<style scoped>
.page {
    max-width: 1000px;
    margin: 0 auto;
    padding: 24px 16px;
}
.title {
    margin-bottom: 16px;
}
.toolbar {
    display: flex;
    gap: 12px;
    margin-bottom: 12px;
}
.search-input {
    max-width: 320px;
}
.breadcrumb {
    margin-bottom: 12px;
}
.upload-progress {
    margin-bottom: 12px;
}
.file-table {
    width: 100%;
}
.name-cell {
    display: inline-flex;
    align-items: center;
    gap: 6px;
}
.dir-icon {
    color: #e6a23c;
}
.preview-body {
    display: flex;
    justify-content: center;
}
.preview-image {
    max-width: 100%;
    max-height: 70vh;
}
.preview-video {
    width: 100%;
    max-height: 70vh;
}
.preview-iframe {
    width: 100%;
    height: 70vh;
    border: none;
}
</style>
