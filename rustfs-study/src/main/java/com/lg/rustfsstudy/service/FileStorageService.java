package com.lg.rustfsstudy.service;

import com.lg.rustfsstudy.dto.FileItemVO;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;

import java.util.List;

/**
 * 文件存储服务接口（基于 RustFS / S3 协议）。
 */
public interface FileStorageService {

    /**
     * 查询文件列表。
     * <ul>
     *   <li>keyword 为空：目录浏览模式，用 delimiter="/" 只返回 prefix 当前层级下的文件夹和文件</li>
     *   <li>keyword 非空：搜索模式，递归全部对象按关键字忽略大小写模糊匹配</li>
     * </ul>
     *
     * @param prefix  前缀路径（模拟目录），空串表示根目录
     * @param keyword 文件名关键字，忽略大小写模糊匹配，可为空
     * @return 浏览模式下列表为文件夹在前（按名称排序）、文件在后（按修改时间倒序）
     */
    List<FileItemVO> list(String prefix, String keyword);

    /**
     * 上传文件。
     *
     * @param file   multipart 文件
     * @param prefix 目标前缀路径，空串表示根目录
     * @return 上传后的对象 key
     */
    String upload(MultipartFile file, String prefix);

    /**
     * 获取对象输入流（下载与预览共用，由调用方决定响应头 disposition）。
     * 注意：返回的流由调用方负责交给 Spring 消息转换器写出，不能提前关闭。
     *
     * @param key 对象 key
     * @return S3 对象响应流（内含对象元数据）
     */
    ResponseInputStream<GetObjectResponse> getObjectStream(String key);

    /**
     * 删除文件或文件夹。
     * key 以 / 结尾时视为文件夹，递归删除该前缀下的所有对象。
     *
     * @param key 对象 key 或以 / 结尾的文件夹前缀
     */
    void delete(String key);
}