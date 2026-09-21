package com.lg.rustfsstudy.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

import java.net.URI;

/**
 * S3 客户端配置。
 * 注意：RustFS 默认使用 path-style 访问，必须开启 forcePathStyle(true)，
 * 否则 SDK 会按 virtual-host 风格（bucket.host）拼接地址导致连接失败。
 */
@Configuration
public class S3Config {

    @Bean(destroyMethod = "close")
    public S3Client s3Client(RustfsProperties properties) {
        return S3Client.builder()
                .endpointOverride(URI.create(properties.getEndpoint()))
                .region(Region.of(properties.getRegion()))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(properties.getAccessKey(), properties.getSecretKey())
                ))
                // RustFS 默认 path-style；virtual-host 风格需额外配置 RUSTFS_SERVER_DOMAINS
                .forcePathStyle(true)
                .build();
    }
}