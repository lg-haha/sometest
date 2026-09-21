package com.lg.rustfsstudy.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * 文件/文件夹列表项视图对象。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FileItemVO {

    /** 类型：文件夹 */
    public static final String TYPE_DIR = "DIR";
    /** 类型：文件 */
    public static final String TYPE_FILE = "FILE";

    /** 对象完整 key（文件夹为以 / 结尾的前缀路径） */
    private String key;

    /** 显示名称（当前层级下的文件/文件夹名） */
    private String name;

    /** 文件大小（字节），文件夹为 null */
    private Long size;

    /** 最后修改时间，文件夹为 null */
    private Instant lastModified;

    /** 类型：DIR-文件夹，FILE-文件 */
    private String type;
}
