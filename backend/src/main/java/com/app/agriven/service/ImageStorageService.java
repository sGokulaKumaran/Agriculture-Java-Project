package com.app.agriven.service;

import org.springframework.web.multipart.MultipartFile;

public interface ImageStorageService {

    long MAX_IMAGE_BYTES = 5L * 1024L * 1024L;
    String MAX_IMAGE_SIZE_MESSAGE = "Image file must be 5 MB or smaller";

    String storeProductImage(MultipartFile file);
}
