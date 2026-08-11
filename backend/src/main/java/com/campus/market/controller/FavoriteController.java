package com.campus.market.controller;

import com.campus.market.common.ApiResponse;
import com.campus.market.common.PageVO;
import com.campus.market.dto.FavoriteListQuery;
import com.campus.market.security.SecurityUtils;
import com.campus.market.service.FavoriteService;
import com.campus.market.vo.FavoriteGoodsVO;
import com.campus.market.vo.FavoriteStatusVO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.validation.annotation.Validated;

@RestController
@RequestMapping("/favorites")
@RequiredArgsConstructor
@Validated
public class FavoriteController {

    private final FavoriteService favoriteService;

    @PostMapping("/{goodsId}")
    public ApiResponse<FavoriteStatusVO> add(@PathVariable @Positive Long goodsId) {
        return ApiResponse.success("收藏成功", favoriteService.add(SecurityUtils.currentUserId(), goodsId));
    }

    @DeleteMapping("/{goodsId}")
    public ApiResponse<FavoriteStatusVO> remove(@PathVariable @Positive Long goodsId) {
        return ApiResponse.success("已取消收藏", favoriteService.remove(SecurityUtils.currentUserId(), goodsId));
    }

    @GetMapping("/{goodsId}/status")
    public ApiResponse<FavoriteStatusVO> status(@PathVariable @Positive Long goodsId) {
        return ApiResponse.success(favoriteService.status(SecurityUtils.currentUserId(), goodsId));
    }

    @GetMapping("/my")
    public ApiResponse<PageVO<FavoriteGoodsVO>> list(@Valid FavoriteListQuery query) {
        return ApiResponse.success(favoriteService.list(SecurityUtils.currentUserId(), query));
    }
}
