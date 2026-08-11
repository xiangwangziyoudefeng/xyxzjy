package com.campus.market.controller;

import com.campus.market.common.ApiResponse;
import com.campus.market.service.ImageStorageService;
import com.campus.market.service.StoredImage;
import com.campus.market.vo.ImageUploadVO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Authenticated file upload API.
 */
@RestController
@RequestMapping("/files")
@RequiredArgsConstructor
public class FileController {

    private final ImageStorageService imageStorageService;

    @PostMapping(value = "/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<ImageUploadVO> uploadImage(@RequestPart("file") MultipartFile file) {
        StoredImage stored = imageStorageService.store(file);
        return ApiResponse.success(new ImageUploadVO(stored.objectName(), stored.url()));
    }
}
