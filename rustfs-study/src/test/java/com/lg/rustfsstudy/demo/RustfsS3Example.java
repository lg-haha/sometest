package com.lg.rustfsstudy.demo;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;

import java.net.URI;
import java.nio.file.Paths;

/**
 * @PackageName: com.lg.rustfsstudy.demo
 * @ClassName: RustfsS3Example
 * @Description:
 * @author: lg
 * @data: 2026/9/15 15:23
 */
@SpringBootTest
public class RustfsS3Example {
    S3Client s3Client = S3Client.builder()
            .endpointOverride(URI.create("http://localhost:9100"))
            .region(Region.US_EAST_1)
            .credentialsProvider(
                    StaticCredentialsProvider.create(
                            AwsBasicCredentials.create("fadk67IC9Fypjj6x1boR", "2TzcvDc2ue88gN84RzhJ42RfslXdDj5nvQZ4W9ss")
                    )
            )
            .forcePathStyle(true)
            .build();


    @Test
    public void testListBuckets() {
        System.out.println(s3Client.listBuckets());
    }

    @Test
    public void List(){
        ListObjectsV2Response listResponse = s3Client.listObjectsV2(ListObjectsV2Request.builder().bucket("my-first").build());
        listResponse.contents().forEach(obj -> System.out.println("Found object: " + obj.key()));
    }

    @Test
    public void test() {
        // 1. Initialize S3 client
        S3Client s3 = S3Client.builder()
                .endpointOverride(URI.create("http://localhost:9100")) // RustFS S3 API address
                .region(Region.US_EAST_1) // RustFS default region
                .credentialsProvider(
                        StaticCredentialsProvider.create(
                                AwsBasicCredentials.create("fadk67IC9Fypjj6x1boR", "2TzcvDc2ue88gN84RzhJ42RfslXdDj5nvQZ4W9ss")
                        )
                )
                // RustFS uses path-style URLs by default; virtual-host style requires RUSTFS_SERVER_DOMAINS
                .forcePathStyle(true)
                .build();
        System.out.println(s3.listBuckets());
        // 2. Create bucket
        String bucket = "my-bucket";
        try {
            s3.createBucket(CreateBucketRequest.builder().bucket(bucket).build());
            System.out.println("Bucket created: " + bucket);
        } catch (BucketAlreadyExistsException | BucketAlreadyOwnedByYouException e) {
            System.out.println("Bucket already exists.");
        }
        // 3. Upload file
        s3.putObject(
                PutObjectRequest.builder().bucket(bucket).key("hello.txt").build(),
                Paths.get("C:\\Users\\86185\\Desktop\\apps\\业务库 设备问题记录.docx")
        );
        System.out.println("Uploaded hello.txt");
        // 4. Download file
        s3.getObject(
                GetObjectRequest.builder().bucket(bucket).key("hello.txt").build(),
                Paths.get("downloaded-hello.txt")
        );
        System.out.println("Downloaded hello.txt");
        // 5. List objects
        ListObjectsV2Response listResponse = s3.listObjectsV2(ListObjectsV2Request.builder().bucket(bucket).build());
        listResponse.contents().forEach(obj -> System.out.println("Found object: " + obj.key()));
        // 6. Delete object
        s3.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key("hello.txt").build());
        System.out.println("Deleted hello.txt");
        // 7. Delete bucket (optional)
        // s3.deleteBucket(DeleteBucketRequest.builder().bucket(bucket).build());
    }
}
