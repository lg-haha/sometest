# RustFS 使用指南

本文档总结 RustFS 的基本概念、部署方式、常用操作和在本模块（rustfs-study）中的实践，以及实际踩过的坑。

## 目录

- [1. RustFS 是什么](#1-rustfs-是什么)
- [2. 核心概念（S3 协议模型）](#2-核心概念s3-协议模型)
- [3. 部署与配置](#3-部署与配置)
- [4. 常用客户端与操作](#4-常用客户端与操作)
- [5. Java SDK 常用操作（本模块实践）](#5-java-sdk-常用操作本模块实践)
- [6. 常用知识与进阶用法](#6-常用知识与进阶用法)
- [7. 踩坑记录与注意事项](#7-踩坑记录与注意事项)
- [8. 本模块代码索引](#8-本模块代码索引)

---

## 1. RustFS 是什么

RustFS 是用 **Rust 编写的高性能分布式对象存储**，**完全兼容 S3 协议**，可理解为 MinIO 的替代品（MinIO 社区版进入维护模式后，RustFS 是常见的国产平替选择）。

特点：

- **S3 全兼容**：AWS SDK、AWS CLI、mc、s3cmd 等所有 S3 生态工具直接可用，只需把 endpoint 指向 RustFS
- **高性能**：Rust 实现，内存占用低（空载约 100MB 量级），适合边缘/小型部署，也支持多机多盘分布式
- **自带 Web 控制台**：可视化管理 bucket、对象、用户、策略
- **兼容 MinIO 环境变量**：`MINIO_*` 变量可直接迁移

与 MinIO 对比（简要）：

| 维度 | RustFS | MinIO |
|---|---|---|
| 语言 | Rust | Go |
| S3 兼容性 | 完全兼容 | 完全兼容 |
| 许可证 | Apache 2.0 | AGPLv3（商用受限） |
| 维护状态 | 活跃 | 社区版维护模式 |

## 2. 核心概念（S3 协议模型）

RustFS 遵循 S3 协议的数据模型，理解这几个概念就理解了全部用法：

| 概念 | 说明 | 类比 |
|---|---|---|
| **Bucket（桶）** | 对象的顶层容器，全局唯一命名，有自己的策略/生命周期配置 | 网盘的"盘" |
| **Object（对象）** | 存储的基本单位 = key + 数据 + 元数据（Content-Type 等） | 文件 |
| **Key** | 对象的完整路径名，UTF-8 字符串，最长 1024 字节 | 文件路径 |
| **Prefix（前缀）** | key 的共同前缀，配合 delimiter 模拟目录 | 文件夹（模拟的） |
| **元数据** | 每个对象带 Content-Type、Content-Length、自定义 x-amz-meta-* 等 | 文件属性 |

**最重要的一条认知：S3 没有真正的文件夹。** 所有对象都是扁平的 key。`docs/a.txt` 里的 `docs/` 只是 key 的一部分。所谓"文件夹"是客户端用 `delimiter="/"` 查询时，服务端把共同前缀聚合出来的视图。本模块的目录浏览功能正是基于这一点实现的。

## 3. 部署与配置

### 3.1 Docker 快速部署（推荐）

```bash
docker run -d \
  --name rustfs \
  -p 9000:9000 \
  -p 9001:9001 \
  -v /data/rustfs:/data \
  -e RUSTFS_ACCESS_KEY=admin \
  -e RUSTFS_SECRET_KEY=Admin@123456 \
  -e RUSTFS_CONSOLE_ENABLE=true \
  rustfs/rustfs:latest
```

> 注意：挂载目录需 `chown 10001:10001 /data/rustfs`（容器以 UID 10001 运行），否则权限不足启动失败。

### 3.2 端口

| 端口 | 用途 |
|---|---|
| **9000** | S3 API（程序读写、SDK 连接） |
| **9001** | Web 控制台（浏览器访问 `http://ip:9001`，用 AK/SK 登录） |

> 本机部署用的是 **9100** 端口（S3 API），见 `application.yaml` 的 `rustfs.endpoint`。

### 3.3 常用环境变量

| 变量 | 默认值 | 说明 |
|---|---|---|
| `RUSTFS_ACCESS_KEY` | `rustfsadmin` | 管理员 Access Key（生产必改） |
| `RUSTFS_SECRET_KEY` | `rustfsadmin` | 管理员 Secret Key（生产必改） |
| `RUSTFS_ADDRESS` | `0.0.0.0:9000` | S3 API 监听地址 |
| `RUSTFS_CONSOLE_ENABLE` | `false` | 是否启用 Web 控制台 |
| `RUSTFS_CONSOLE_ADDRESS` | `0.0.0.0:9001` | 控制台监听地址 |
| `RUSTFS_VOLUMES` | — | 数据卷，多盘部署支持 `{1...4}` 展开语法 |
| `RUSTFS_SERVER_DOMAINS` | — | virtual-host 风格访问所需域名（见 7.1 坑） |
| `RUSTFS_TLS_PATH` | — | TLS 证书目录（启用 HTTPS） |

凭据也支持 `RUSTFS_ACCESS_KEY_FILE` / `RUSTFS_SECRET_KEY_FILE` 从文件读取（适合 K8s Secret）；两种来源同时设置会报错退出。

## 4. 常用客户端与操作

### 4.1 AWS CLI

```bash
# 配置（任意写一个 profile，endpoint 用 --endpoint-url 指定）
aws configure --profile rustfs
# AK/SK 填 RustFS 的凭据，region 填 us-east-1

# 常用命令（都要带 --endpoint-url）
alias s3="aws s3 --endpoint-url http://localhost:9100 --profile rustfs"

s3 mb s3://my-bucket                  # 创建桶
s3 ls                                 # 列出所有桶
s3 ls s3://my-bucket/docs/            # 按"目录"列出对象
s3 cp a.txt s3://my-bucket/docs/      # 上传
s3 cp s3://my-bucket/docs/a.txt .     # 下载
s3 rm s3://my-bucket/docs/a.txt       # 删除
s3 rm s3://my-bucket/docs/ --recursive # 递归删除"文件夹"
s3 sync ./local s3://my-bucket/backup/ # 目录同步
s3 presign s3://my-bucket/a.txt --expires-in 3600  # 生成预签名 URL（1 小时有效）
```

### 4.2 MinIO Client（mc）

```bash
mc alias set rustfs http://localhost:9100 <ACCESS_KEY> <SECRET_KEY>
mc ls rustfs/my-bucket
mc cp a.txt rustfs/my-bucket/docs/
mc mirror ./local rustfs/my-bucket/backup/   # 镜像同步
mc admin info rustfs                          # 服务端信息
```

### 4.3 Web 控制台

浏览器访问 `http://localhost:9001`（或部署时映射的端口），用 AK/SK 登录，可视化完成 bucket 管理、对象上传下载预览、权限策略配置。

## 5. Java SDK 常用操作（本模块实践）

本模块使用 **AWS SDK for Java v2**（`software.amazon.awssdk:s3:2.25.27`）。所有 S3 兼容存储（RustFS/MinIO/阿里云 OSS/腾讯云 COS）的代码写法一致，只有 endpoint 和 path-style 配置不同。

### 5.1 客户端创建（`config/S3Config.java`）

```java
S3Client s3 = S3Client.builder()
        .endpointOverride(URI.create("http://localhost:9100")) // RustFS 地址
        .region(Region.US_EAST_1)                              // RustFS 默认 us-east-1
        .credentialsProvider(StaticCredentialsProvider.create(
                AwsBasicCredentials.create(accessKey, secretKey)))
        .forcePathStyle(true)  // ★ 必须！见 7.1
        .build();
```

### 5.2 常用操作一览

```java
// 创建桶（幂等处理）
try {
    s3.createBucket(b -> b.bucket("my-bucket"));
} catch (BucketAlreadyOwnedByYouException | BucketAlreadyExistsException e) {
    // 已存在
}

// 上传（流式，不进内存）
s3.putObject(
    PutObjectRequest.builder().bucket(bucket).key(key)
        .contentType(file.getContentType())
        .contentLength(file.getSize()).build(),
    RequestBody.fromInputStream(file.getInputStream(), file.getSize()));

// 下载（返回 ResponseInputStream，可直接转发给 HTTP 响应）
ResponseInputStream<GetObjectResponse> in =
    s3.getObject(b -> b.bucket(bucket).key(key));
// 元数据：in.response().contentType() / contentLength()

// 列举 - 平铺全部（搜索场景）
s3.listObjectsV2Paginator(b -> b.bucket(bucket))
        .contents().forEach(obj -> ...);

// 列举 - 按目录层级（浏览场景）★
s3.listObjectsV2Paginator(b -> b.bucket(bucket).prefix("docs/").delimiter("/"))
        .forEach(page -> {
            page.commonPrefixes();  // 子"文件夹"
            page.contents();        // 当前层文件
        });

// 删除单个
s3.deleteObject(b -> b.bucket(bucket).key(key));

// 批量删除（递归删"文件夹"：先 list prefix，再分批删，单批 ≤1000）
s3.deleteObjects(b -> b.bucket(bucket)
        .delete(d -> d.objects(objectIdentifiers)));

// 生成预签名 URL（浏览器直连下载/预览，不经过后端转发）
S3Presigner presigner = S3Presigner.builder()
        .endpointOverride(...).region(...).credentialsProvider(...)
        .serviceConfiguration(S3Configuration.builder().pathStyleEnabled(true).build())
        .build();
String url = presigner.presignGetObject(r -> r.signatureDuration(Duration.ofHours(1))
        .getObjectRequest(g -> g.bucket(bucket).key(key)))
        .url().toString();
```

### 5.3 本模块的对应实现

| 功能 | 代码位置 | 要点 |
|---|---|---|
| 列表/目录浏览/搜索 | `FileStorageServiceImpl#list` | 浏览用 delimiter="/"；搜索递归；分页器遍历 |
| 上传 | `FileStorageServiceImpl#upload` | 流式 + contentType/contentLength |
| 下载/预览 | `FileController#buildStreamResponse` | InputStreamResource 流式转发；inline/attachment 之别 |
| 删除（含文件夹递归） | `FileStorageServiceImpl#delete` | key 以 `/` 结尾走批量删除 |
| 完整 demo（建桶到删除全流程） | `src/test/.../demo/RustfsS3Example.java` | 可单跑的 JUnit 示例 |

## 6. 常用知识与进阶用法

### 6.1 分页

`listObjectsV2` 单页最多返回 **1000** 条。对象多了必须分页：SDK v2 用 `listObjectsV2Paginator` 自动翻页；手动分页用响应里的 `nextContinuationToken` 传给下一次请求。**不要假设一次能列完。**

### 6.2 分片上传（Multipart Upload）

大于 ~100MB 的文件建议分片上传：初始化（`createMultipartUpload`）→ 逐片上传（`uploadPart`，每片 5MB~5GB）→ 合并（`completeMultipartUpload`）。好处：断点续传、并行提速、失败只重传一片。SDK 也提供 `S3TransferManager` 自动处理分片。

### 6.3 预签名 URL（Presigned URL）

用 AK/SK 对一个操作（GET/PUT）签名生成限时 URL，第三方无需凭据即可下载/上传。典型场景：浏览器直连存储下载大文件/预览，**减轻后端带宽压力**。前提：浏览器网络可达 RustFS，且域名/path-style 配置正确。

### 6.4 生命周期规则（Lifecycle）

给 bucket 配置规则自动清理：如"日志前缀 `logs/` 下对象 30 天后删除"。SDK：`putBucketLifecycleConfiguration`。

### 6.5 访问控制

- **桶策略（Bucket Policy）**：JSON 策略控制匿名读/写，如公开静态资源桶
- **IAM 用户/策略**：控制台可创建子用户，按最小权限授权
- 默认全部私有，需凭据签名访问

### 6.6 对象锁与版本控制

- **版本控制（Versioning）**：`putBucketVersioning` 开启后，覆盖/删除保留历史版本，可恢复
- **对象锁（Object Lock / WORM）**：防篡改防删除，合规场景使用，创建桶时需开启

### 6.7 存储分布式部署

生产多机部署用 `RUSTFS_VOLUMES=http://node{1...4}:9000/data/disk{1...4}` 语法指定多节点多盘，数据自动纠删码（Erasure Coding）分片冗余，可容忍部分盘/节点故障。

## 7. 踩坑记录与注意事项

### 7.1 path-style 必须开启（最常见坑）

S3 有两种寻址方式：

- **virtual-host 风格**：`http://bucket.localhost:9100/key`（AWS 默认）
- **path 风格**：`http://localhost:9100/bucket/key`（RustFS/MinIO 默认）

SDK 不设置时默认 virtual-host，会把 bucket 名拼进域名导致 DNS 解析失败。**连接 RustFS 必须 `forcePathStyle(true)`**；若要用 virtual-host 风格，需配置 `RUSTFS_SERVER_DOMAINS` 并保证泛域名解析。预签名 URL 同理（`pathStyleEnabled(true)`）。

### 7.2 中文文件名两处编码（本模块实测）

- **上传**：Tomcat 默认不按 UTF-8 解析 multipart 文件名 → key 乱码。修复：`server.servlet.encoding.charset=UTF-8` + `force=true`
- **下载/预览响应头**：`Content-Disposition` 需 RFC 5987 编码（`filename*=UTF-8''%E4%B8%AD...`），用 Spring 的 `ContentDisposition.filename(name, UTF_8)` 自动生成
- Windows 上用 curl 测中文名上传失败是 curl 自身编码问题，浏览器不受影响；命令行验证改用 Python

### 7.3 流式传输，不要读进内存

- 上传：`RequestBody.fromInputStream(in, size)`，不要 `fromBytes`
- 下载/预览：`InputStreamResource` 包装 `ResponseInputStream` 直接转发
- Spring Controller 返回流时**不能用 try-with-resources 提前关流**（消息转换器还没写完）

### 7.4 "文件夹"的真相

- 删文件夹 = 删除该前缀下所有对象（本模块已实现递归批量删除）
- 空文件夹不存在——除非显式上传一个以 `/` 结尾的 0 字节占位对象
- 移动/重命名 = 复制 + 删除（S3 无 rename 原子操作）

### 7.5 批量删除上限

`deleteObjects` 单次最多 **1000** 个 key，超出需分批（本模块 `DELETE_BATCH_SIZE = 1000`）。

### 7.6 其他

- bucket 命名规则：3-63 字符，小写字母/数字/中划线，不能含下划线和大写
- region 对 RustFS 无实际意义，但 SDK 要求必填，统一用 `us-east-1`
- 生产环境务必修改默认 AK/SK，数据目录挂载到可靠磁盘，必要时启用 TLS

## 8. 本模块代码索引

```
rustfs-study/
├── 前后端一体化结构详解.md          ← 本 demo 的前后端架构文档
├── RUSTFS-使用指南.md               ← 本文档
├── src/main/java/com/lg/rustfsstudy/
│   ├── config/S3Config.java         ← S3Client 构建（path-style 示例）
│   ├── service/impl/FileStorageServiceImpl.java  ← 列举/上传/下载/删除实战
│   └── controller/FileController.java            ← 流式响应、中文文件名处理
├── src/test/java/com/lg/rustfsstudy/demo/
│   └── RustfsS3Example.java         ← SDK 全流程可跑示例（建桶→上传→下载→列举→删除）
└── src/main/resources/application.yaml  ← endpoint/凭据/编码配置
```

---

## 参考资料

- [RustFS 官方文档 - Docker 安装](https://docs.rustfs.com.cn/installation/docker/)
- [RustFS 保姆级教程：Docker 快速部署](https://www.cnblogs.com/rsfs/articles/21145268)
- [RustFS 部署指南：环境变量配置与 TLS 实践](https://blog.gitcode.com/24af09d65afc782d0d2728b3a536bcba.html)
- [MinIO 到 RustFS 迁移](https://www.cnblogs.com/rsfs/p/20050416/worried-about-minio-maintenance-affecting-your-business-three-lines-of-configuration-enable-zzdpof)
- [AWS SDK for Java v2 官方文档](https://docs.aws.amazon.com/sdk-for-java/latest/developer-guide/home.html)
