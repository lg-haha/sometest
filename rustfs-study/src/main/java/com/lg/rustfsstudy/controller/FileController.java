package com.lg.rustfsstudy.controller;

import com.lg.rustfsstudy.dto.FileItemVO;
import com.lg.rustfsstudy.service.FileStorageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;

import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 文件管理接口：查询、上传、下载、预览、删除。
 */
@Slf4j
@RestController
@RequestMapping("/api/files")
public class FileController {

    private final FileStorageService fileStorageService;

    public FileController(FileStorageService fileStorageService) {
        this.fileStorageService = fileStorageService;
    }

    /**
     * 查询文件列表，支持前缀路径与关键字过滤。
     */
    @GetMapping
    public List<FileItemVO> list(@RequestParam(defaultValue = "") String prefix,
                                 @RequestParam(required = false) String keyword) {
        return fileStorageService.list(prefix, keyword);
    }

    /**
     * 上传文件（multipart）。
     */
    @PostMapping("/upload")
    public String upload(@RequestParam("file") MultipartFile file,
                         @RequestParam(defaultValue = "") String prefix) {
        return fileStorageService.upload(file, prefix);
    }

    /**
     * 下载文件（Content-Disposition: attachment）。
     */
    @GetMapping("/download")
    public ResponseEntity<InputStreamResource> download(@RequestParam String key) {
        return buildStreamResponse(key, ContentDisposition.attachment());
    }

    /**
     * 预览文件（Content-Disposition: inline），浏览器可直接渲染图片/PDF/文本/视频。
     */
    @GetMapping("/preview")
    public ResponseEntity<InputStreamResource> preview(@RequestParam String key) {
        return buildStreamResponse(key, ContentDisposition.inline());
    }

    /**
     * 删除文件。
     */
    @DeleteMapping
    public String delete(@RequestParam String key) {
        fileStorageService.delete(key);
        return key;
    }

    /**
     * 构建流式响应。
     * 注意：InputStreamResource 由 Spring 消息转换器负责写出并关闭，这里不能用 try-with-resources。
     * 中文文件名通过 filename(name, UTF_8) 自动生成 RFC 5987 filename*= 编码。
     */
    private ResponseEntity<InputStreamResource> buildStreamResponse(String key,
                                                                    ContentDisposition.Builder dispositionBuilder) {
        ResponseInputStream<GetObjectResponse> s3Stream = fileStorageService.getObjectStream(key);
        GetObjectResponse metadata = s3Stream.response();

        // 文件名取 key 的最后一段
        String fileName = key.substring(key.lastIndexOf('/') + 1);
        // Content-Type：优先对象元数据，其次按文件名猜测，兜底 octet-stream
        String contentType = metadata.contentType();
        if (contentType == null || contentType.isBlank()) {
            contentType = URLConnection.guessContentTypeFromName(fileName);
        }
        if (contentType == null) {
            contentType = MediaType.APPLICATION_OCTET_STREAM_VALUE;
        }

        ContentDisposition disposition = dispositionBuilder
                .filename(fileName, StandardCharsets.UTF_8)
                .build();

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(MediaType.parseMediaType(contentType))
                .contentLength(metadata.contentLength())
                .body(new InputStreamResource(s3Stream));
    }
}