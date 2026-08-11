package com.campus.market.controller;

import com.campus.market.common.ApiResponse;
import com.campus.market.dto.ReportCreateRequest;
import com.campus.market.security.SecurityUtils;
import com.campus.market.service.CommunityService;
import com.campus.market.vo.PublicNoticeVO;
import com.campus.market.vo.ReportSubmissionVO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping
@RequiredArgsConstructor
@Validated
public class CommunityController {
    private final CommunityService communityService;

    @PostMapping("/reports")
    public ResponseEntity<ApiResponse<ReportSubmissionVO>> report(@Valid @RequestBody ReportCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created("举报已提交，平台将尽快处理",
                communityService.createGoodsReport(SecurityUtils.currentUserId(), request)));
    }

    @GetMapping("/notices")
    public ApiResponse<List<PublicNoticeVO>> notices(
            @RequestParam(defaultValue = "5") @Min(1) @Max(10) int size) {
        return ApiResponse.success(communityService.publishedNotices(size));
    }
}
