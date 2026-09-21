package com.lg.rustfsstudy.service.impl;

import com.lg.rustfsstudy.config.RustfsProperties;
import com.lg.rustfsstudy.dto.FileItemVO;
import com.lg.rustfsstudy.service.FileStorageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CommonPrefix;
import software.amazon.awssdk.services.s3.model.Delete;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectsRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Response;
import software.amazon.awssdk.services.s3.model.ObjectIdentifier;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Object;
import software.amazon.awssdk.services.s3.paginators.ListObjectsV2Iterable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 文件存储服务实现（RustFS / S3 协议）。
 * S3 协议没有真正的文件夹概念，通过 prefix + delimiter="/" 模拟目录层级。
 */
@Slf4j
@Service
public class FileStorageServiceImpl implements FileStorageService {

    /** S3 批量删除单次上限 */
    private static final int DELETE_BATCH_SIZE = 1000;

    private final S3Client s3Client;
    private final RustfsProperties properties;

    public FileStorageServiceImpl(S3Client s3Client, RustfsProperties properties) {
        this.s3Client = s3Client;
        this.properties = properties;
    }

    @Override
    public List<FileItemVO> list(String prefix, String keyword) {
        String bucket = properties.getBucket();
        // keyword 非空走递归搜索；否则走目录浏览（只返回当前层级）
        List<FileItemVO> result = StringUtils.hasText(keyword)
                ? searchAll(bucket, prefix, keyword)
                : browse(bucket, prefix);
        log.info("查询文件列表 bucket={}, prefix={}, keyword={}, 命中 {} 条", bucket, prefix, keyword, result.size());
        return result;
    }

    /**
     * 目录浏览模式：delimiter="/" 使 S3 把共同前缀聚合成"文件夹"（commonPrefixes），
     * 只返回当前层级的文件夹和文件。
     */
    private List<FileItemVO> browse(String bucket, String prefix) {
        ListObjectsV2Request.Builder requestBuilder = ListObjectsV2Request.builder()
                .bucket(bucket)
                .delimiter("/");
        if (StringUtils.hasText(prefix)) {
            requestBuilder.prefix(prefix);
        }
        ListObjectsV2Iterable pages = s3Client.listObjectsV2Paginator(requestBuilder.build());

        List<FileItemVO> dirs = new ArrayList<>();
        List<FileItemVO> files = new ArrayList<>();
        for (ListObjectsV2Response page : pages) {
            // 文件夹（共同前缀）
            for (CommonPrefix cp : page.commonPrefixes()) {
                String dirKey = cp.prefix();
                // 显示名取去掉结尾 / 后的最后一段
                String withoutSlash = dirKey.substring(0, dirKey.length() - 1);
                String name = withoutSlash.substring(withoutSlash.lastIndexOf('/') + 1);
                dirs.add(new FileItemVO(dirKey, name, null, null, FileItemVO.TYPE_DIR));
            }
            // 当前层级的文件
            for (S3Object obj : page.contents()) {
                // 跳过目录占位对象（以 / 结尾，或与当前 prefix 相同）
                if (obj.key().endsWith("/")) {
                    continue;
                }
                String name = obj.key().substring(obj.key().lastIndexOf('/') + 1);
                files.add(new FileItemVO(obj.key(), name, obj.size(), obj.lastModified(), FileItemVO.TYPE_FILE));
            }
        }
        // 文件夹按名称升序在前，文件按修改时间倒序在后
        dirs.sort(Comparator.comparing(FileItemVO::getName));
        files.sort(Comparator.comparing(FileItemVO::getLastModified, Comparator.nullsLast(Comparator.reverseOrder())));
        dirs.addAll(files);
        return dirs;
    }

    /**
     * 搜索模式：递归遍历全部对象，按关键字忽略大小写模糊匹配，只返回文件。
     */
    private List<FileItemVO> searchAll(String bucket, String prefix, String keyword) {
        ListObjectsV2Request.Builder requestBuilder = ListObjectsV2Request.builder().bucket(bucket);
        if (StringUtils.hasText(prefix)) {
            requestBuilder.prefix(prefix);
        }
        ListObjectsV2Iterable pages = s3Client.listObjectsV2Paginator(requestBuilder.build());

        String lowerKeyword = keyword.toLowerCase();
        List<FileItemVO> result = new ArrayList<>();
        for (S3Object obj : pages.contents()) {
            if (obj.key().endsWith("/")) {
                continue;
            }
            if (!obj.key().toLowerCase().contains(lowerKeyword)) {
                continue;
            }
            String name = obj.key().substring(obj.key().lastIndexOf('/') + 1);
            result.add(new FileItemVO(obj.key(), name, obj.size(), obj.lastModified(), FileItemVO.TYPE_FILE));
        }
        result.sort(Comparator.comparing(FileItemVO::getLastModified, Comparator.nullsLast(Comparator.reverseOrder())));
        return result;
    }

    @Override
    public String upload(MultipartFile file, String prefix) {
        String bucket = properties.getBucket();
        String fileName = StringUtils.hasText(file.getOriginalFilename())
                ? file.getOriginalFilename() : file.getName();
        String key = (StringUtils.hasText(prefix) ? prefix : "") + fileName;

        PutObjectRequest putRequest = PutObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .contentType(file.getContentType())
                .contentLength(file.getSize())
                .build();
        try {
            // 流式上传，不把文件读进内存
            s3Client.putObject(putRequest, RequestBody.fromInputStream(file.getInputStream(), file.getSize()));
        } catch (IOException e) {
            log.error("上传文件失败 bucket={}, key={}", bucket, key, e);
            throw new IllegalStateException("上传文件失败: " + key, e);
        }
        log.info("上传文件成功 bucket={}, key={}, size={}", bucket, key, file.getSize());
        return key;
    }

    @Override
    public ResponseInputStream<GetObjectResponse> getObjectStream(String key) {
        // 返回的流由 Controller 交给消息转换器写出并关闭，此处不能提前关闭
        return s3Client.getObject(GetObjectRequest.builder()
                .bucket(properties.getBucket())
                .key(key)
                .build());
    }

    @Override
    public void delete(String key) {
        String bucket = properties.getBucket();
        if (!key.endsWith("/")) {
            // 普通文件：单个删除
            s3Client.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(key).build());
            log.info("删除文件成功 bucket={}, key={}", bucket, key);
            return;
        }
        // 文件夹：递归删除该前缀下的所有对象（含目录占位对象本身）
        ListObjectsV2Iterable pages = s3Client.listObjectsV2Paginator(
                ListObjectsV2Request.builder().bucket(bucket).prefix(key).build());
        List<ObjectIdentifier> batch = new ArrayList<>(DELETE_BATCH_SIZE);
        int total = 0;
        for (S3Object obj : pages.contents()) {
            batch.add(ObjectIdentifier.builder().key(obj.key()).build());
            if (batch.size() >= DELETE_BATCH_SIZE) {
                deleteBatch(bucket, batch);
                total += batch.size();
                batch.clear();
            }
        }
        if (!batch.isEmpty()) {
            deleteBatch(bucket, batch);
            total += batch.size();
        }
        // 兜底删除目录占位对象（有些客户端会创建 0 字节的 "dir/" 对象，listObjects 通常已覆盖）
        s3Client.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(key).build());
        log.info("删除文件夹成功 bucket={}, prefix={}, 共删除 {} 个对象", bucket, key, total);
    }

    /** 批量删除一批对象 */
    private void deleteBatch(String bucket, List<ObjectIdentifier> batch) {
        s3Client.deleteObjects(DeleteObjectsRequest.builder()
                .bucket(bucket)
                .delete(Delete.builder().objects(batch).build())
                .build());
    }
}
