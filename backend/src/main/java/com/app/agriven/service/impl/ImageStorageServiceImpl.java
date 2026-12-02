package com.app.agriven.service.impl;

import com.app.agriven.exception.BadRequestException;
import com.app.agriven.service.ImageStorageService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Service
public class ImageStorageServiceImpl implements ImageStorageService {

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    @Override
    public String storeProductImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Please choose an image file to upload");
        }
        if (file.getSize() > MAX_IMAGE_BYTES) {
            throw new BadRequestException(MAX_IMAGE_SIZE_MESSAGE);
        }

        try {
            byte[] bytes = file.getBytes();
            String extension = detectImageExtension(bytes);
            String filename = UUID.randomUUID().toString().replace("-", "") + extension;
            Path productsDir = Paths.get(uploadDir).toAbsolutePath().normalize().resolve("products");
            Files.createDirectories(productsDir);

            Path destination = productsDir.resolve(filename).normalize();
            if (!destination.startsWith(productsDir)) {
                throw new BadRequestException("Invalid image upload path");
            }
            Files.write(destination, bytes);
            return "/uploads/products/" + filename;
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store uploaded image", ex);
        }
    }

    private String detectImageExtension(byte[] bytes) {
        if (bytes.length >= 3
                && (bytes[0] & 0xFF) == 0xFF
                && (bytes[1] & 0xFF) == 0xD8
                && (bytes[2] & 0xFF) == 0xFF) {
            return ".jpg";
        }
        if (bytes.length >= 8
                && (bytes[0] & 0xFF) == 0x89
                && bytes[1] == 0x50
                && bytes[2] == 0x4E
                && bytes[3] == 0x47
                && bytes[4] == 0x0D
                && bytes[5] == 0x0A
                && bytes[6] == 0x1A
                && bytes[7] == 0x0A) {
            return ".png";
        }
        if (bytes.length >= 12
                && "RIFF".equals(new String(bytes, 0, 4, StandardCharsets.US_ASCII))
                && "WEBP".equals(new String(bytes, 8, 4, StandardCharsets.US_ASCII))) {
            return ".webp";
        }
        throw new BadRequestException("Only valid JPG, PNG, and WEBP image files are supported");
    }
}
