package com.example.eventflow_backend.service;

import io.imagekit.client.ImageKitClient;
import io.imagekit.client.okhttp.ImageKitOkHttpClient;
import io.imagekit.models.files.FileUploadParams;
import io.imagekit.models.files.FileUploadResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Service
public class ImageKitService {

    private final ImageKitClient imageKitClient;

    public ImageKitService(
            @Value("${imagekit.private-key}") String privateKey
    ) {
        this.imageKitClient = ImageKitOkHttpClient.builder()
                .privateKey(privateKey)
                .build();
    }

    public String uploadImage(MultipartFile file) throws IOException {

        FileUploadParams params = FileUploadParams.builder()
                .file(file.getBytes())
                .fileName(file.getOriginalFilename())
                .folder("/events")
                .build();

        FileUploadResponse response =
                imageKitClient.files().upload(params);

        return response.url().orElseThrow(
                () -> new IllegalStateException("ImageKit did not return image URL")
        );
    }
}