package com.campus.market.controller;

import com.campus.market.common.ApiResponse;
import com.campus.market.security.SecurityUtils;
import com.campus.market.service.GoodsImageAssociationService;
import com.campus.market.service.StoredImage;
import com.campus.market.vo.ImageUploadVO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import jakarta.validation.constraints.Positive;
import org.springframework.validation.annotation.Validated;

/** Compatibility upload endpoint required by the user-facing publishing workflow. */
@RestController
@RequestMapping("/upload")
@RequiredArgsConstructor
@Validated
public class UploadController {

    private final GoodsImageAssociationService goodsImageAssociationService;

    @PostMapping(value = "/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<ImageUploadVO> uploadImage(
            @RequestPart("file") MultipartFile file,
            @RequestParam(required = false) @Positive(message = "商品ID无效") Long goodsId
    ) {
        StoredImage stored = goodsImageAssociationService.store(file, goodsId, SecurityUtils.currentUserId());
        return ApiResponse.success(new ImageUploadVO(stored.objectName(), stored.url()));
    }
}
