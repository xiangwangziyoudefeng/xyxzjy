package com.campus.market.controller;

import com.campus.market.common.ApiResponse;
import com.campus.market.common.PageVO;
import com.campus.market.dto.GoodsCreateRequest;
import com.campus.market.dto.GoodsListQuery;
import com.campus.market.dto.GoodsUpdateRequest;
import com.campus.market.security.SecurityUtils;
import com.campus.market.service.GoodsService;
import com.campus.market.vo.GoodsDetailVO;
import com.campus.market.vo.GoodsSummaryVO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.validation.annotation.Validated;

/**
 * REST API for goods publishing, discovery and owner management.
 */
@RestController
@RequestMapping("/goods")
@RequiredArgsConstructor
@Validated
public class GoodsController {

    private final GoodsService goodsService;

    @PostMapping
    public ResponseEntity<ApiResponse<GoodsDetailVO>> create(@Valid @RequestBody GoodsCreateRequest request) {
        GoodsDetailVO goods = goodsService.create(SecurityUtils.currentUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created("商品发布成功", goods));
    }

    @GetMapping("/list")
    public ApiResponse<PageVO<GoodsSummaryVO>> list(@Valid GoodsListQuery query) {
        return ApiResponse.success(goodsService.list(query));
    }

    @GetMapping("/my")
    public ApiResponse<PageVO<GoodsSummaryVO>> my(@Valid GoodsListQuery query) {
        return ApiResponse.success(goodsService.my(SecurityUtils.currentUserId(), query));
    }

    @GetMapping("/{id}")
    public ApiResponse<GoodsDetailVO> detail(@PathVariable @Positive(message = "商品ID无效") Long id) {
        return ApiResponse.success(goodsService.detail(id));
    }

    @GetMapping("/{id}/manage")
    public ApiResponse<GoodsDetailVO> manageDetail(
            @PathVariable @Positive(message = "商品ID无效") Long id
    ) {
        return ApiResponse.success(goodsService.manageDetail(SecurityUtils.currentUserId(), id));
    }

    @PutMapping("/{id}")
    public ApiResponse<GoodsDetailVO> update(
            @PathVariable @Positive(message = "商品ID无效") Long id,
            @Valid @RequestBody GoodsUpdateRequest request
    ) {
        return ApiResponse.success("商品修改成功",
                goodsService.update(SecurityUtils.currentUserId(), id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable @Positive(message = "商品ID无效") Long id) {
        goodsService.delete(SecurityUtils.currentUserId(), id);
        return ApiResponse.success("商品删除成功", null);
    }
}
