package com.campus.market.controller;

import com.campus.market.common.ApiResponse;
import com.campus.market.common.PageVO;
import com.campus.market.dto.ReviewCreateRequest;
import com.campus.market.dto.ReviewListQuery;
import com.campus.market.security.SecurityUtils;
import com.campus.market.service.ReviewService;
import com.campus.market.vo.ReviewVO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/reviews")
@RequiredArgsConstructor
@Validated
public class ReviewController {

    private final ReviewService reviewService;

    @PostMapping
    public ResponseEntity<ApiResponse<ReviewVO>> create(@Valid @RequestBody ReviewCreateRequest request) {
        ReviewVO review = reviewService.create(SecurityUtils.currentUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created("评价发布成功", review));
    }

    @GetMapping("/goods/{goodsId}")
    public ApiResponse<PageVO<ReviewVO>> goodsReviews(
            @PathVariable @Positive Long goodsId,
            @Valid ReviewListQuery query
    ) {
        return ApiResponse.success(reviewService.listByGoods(goodsId, query));
    }

    @GetMapping("/user/{userId}")
    public ApiResponse<PageVO<ReviewVO>> userReviews(
            @PathVariable @Positive Long userId,
            @Valid ReviewListQuery query
    ) {
        return ApiResponse.success(reviewService.listByUser(userId, query));
    }
}
