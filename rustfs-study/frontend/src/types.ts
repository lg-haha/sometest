/** 文件/文件夹列表项（与后端 FileItemVO 对应） */
export interface FileItem {
    /** 对象完整 key（文件夹为以 / 结尾的前缀路径） */
    key: string;
    /** 显示名称 */
    name: string;
    /** 文件大小（字节），文件夹为 null */
    size: number | null;
    /** 最后修改时间（ISO 字符串），文件夹为 null */
    lastModified: string | null;
    /** 类型：DIR-文件夹，FILE-文件 */
    type: 'DIR' | 'FILE';
}
