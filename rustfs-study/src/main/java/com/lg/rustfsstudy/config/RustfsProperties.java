package com.lg.rustfsstudy.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * RustFS 连接配置属性。
 * 对应 application.yaml 中 rustfs 前缀的配置项。
 */
@Data
@Component
@ConfigurationProperties(prefix = "rustfs")
public class RustfsProperties {

    /** RustFS S3 API 地址，如 http://localhost:9100 */
    private String endpoint;

    /** 访问密钥 AccessKey */
    private String accessKey;

    /** 访问密钥 SecretKey */
    private String secretKey;

    /** 默认操作的 bucket 名称 */
    private String bucket;

    /** 区域，RustFS 默认 us-east-1 */
    private String region = "us-east-1";
}