package com.fileupload.fileupload.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;


import java.io.IOException;
import java.util.UUID;

@Service
public class StorageService {

    private final S3Client s3Client;
    
    private final String bucket;

    public StorageService(S3Client s3Client, @Value("${storage.bucket}") String bucket) {
        this.s3Client = s3Client;
        this.bucket = bucket;
    }

    public String upload(MultipartFile file) {
        String key = UUID.randomUUID() + "-" + safeName(file.getOriginalFilename());

        PutObjectRequest req = PutObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .contentType(file.getContentType())
                .build();

        try {
            s3Client.putObject(req, RequestBody.fromBytes(file.getBytes()));
            return key;
        } catch (IOException e) {
            throw new RuntimeException("Failed to read file bytes", e);
        } catch (S3Exception e) {
            throw new RuntimeException("S3 upload failed: " + e.awsErrorDetails().errorMessage(), e);
        }
    }

    public byte[] download(String key) {
        GetObjectRequest req = GetObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .build();

        try (ResponseInputStream<GetObjectResponse> stream = s3Client.getObject(req)) {
            return stream.readAllBytes(); // OK for Phase-1 testing
        } catch (NoSuchKeyException e) {
            throw new RuntimeException("File not found: " + key, e);
        } catch (IOException e) {
            throw new RuntimeException("Failed to download file", e);
        } catch (S3Exception e) {
            throw new RuntimeException("S3 download failed: " + e.awsErrorDetails().errorMessage(), e);
        }
    }

    public void delete(String key) {
        DeleteObjectRequest req = DeleteObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .build();

        try {
            s3Client.deleteObject(req);
        } catch (S3Exception e) {
            throw new RuntimeException("S3 delete failed: " + e.awsErrorDetails().errorMessage(), e);
        }
    }

    private String safeName(String original) {
        if (original == null || original.isBlank())
            return "file";
        // basic safety: remove path separators
        return original.replace("\\", "_").replace("/", "_");
    }
}