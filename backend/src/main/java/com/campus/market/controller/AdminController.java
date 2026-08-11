package com.campus.market.controller;

import com.campus.market.common.ApiResponse;
import com.campus.market.common.PageVO;
import com.campus.market.dto.AdminListQuery;
import com.campus.market.dto.AdminCategoryRequest;
import com.campus.market.dto.AdminUserStatusRequest;
import com.campus.market.dto.AdminNoticeRequest;
import com.campus.market.dto.GoodsAuditRequest;
import com.campus.market.dto.GoodsUpdateRequest;
import com.campus.market.dto.AdminGoodsStatusRequest;
import com.campus.market.dto.ReportHandleRequest;
import com.campus.market.security.SecurityUtils;
import com.campus.market.service.AdminService;
import com.campus.market.service.AdminConsoleService;
import com.campus.market.service.AdminOperationLogService;
import com.campus.market.service.ReviewService;
import com.campus.market.dto.ReviewListQuery;
import com.campus.market.vo.ReviewVO;
import com.campus.market.vo.AdminSystemSettingsVO;
import org.springframework.beans.factory.annotation.Value;
import com.campus.market.vo.AdminGoodsVO;
import com.campus.market.vo.AdminCategoryVO;
import com.campus.market.vo.AdminOrderVO;
import com.campus.market.vo.AdminReportVO;
import com.campus.market.vo.AdminStatisticsVO;
import com.campus.market.vo.AdminUserVO;
import com.campus.market.vo.AdminDashboardVO;
import com.campus.market.vo.AdminGoodsDetailVO;
import com.campus.market.vo.AdminNoticeVO;
import com.campus.market.vo.AdminOperationLogVO;
import com.campus.market.vo.AdminUserDetailVO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;

/**
 * REST endpoints for administrators. Method security provides defense in depth.
 */
@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Validated
public class AdminController {

    private final AdminService adminService;
    private final AdminConsoleService adminConsoleService;
    private final AdminOperationLogService operationLogService;
    private final ReviewService reviewService;

    @Value("${app.platform.name:Campus Market}")
    private String platformName;
    @Value("${app.cors.allowed-origins}")
    private String allowedOrigins;
    @Value("${app.rate-limit.enabled:true}")
    private boolean rateLimitEnabled;

    @GetMapping("/users")
    public ApiResponse<PageVO<AdminUserVO>> users(@Valid AdminListQuery query) {
        return ApiResponse.success(adminService.users(query));
    }

    @GetMapping("/users/{id}")
    public ApiResponse<AdminUserDetailVO> userDetail(@PathVariable @Positive(message = "用户ID无效") Long id) {
        return ApiResponse.success(adminConsoleService.userDetail(id));
    }

    @PutMapping("/users/{id}/status")
    public ApiResponse<AdminUserVO> updateUserStatus(
            @PathVariable @Positive(message = "用户ID无效") Long id,
            @Valid @RequestBody AdminUserStatusRequest request
    ) {
        return ApiResponse.success("用户状态更新成功",
                adminService.updateUserStatus(SecurityUtils.currentUserId(), id, request.enabled()));
    }

    @GetMapping("/goods")
    public ApiResponse<PageVO<AdminGoodsVO>> goods(@Valid AdminListQuery query) {
        return ApiResponse.success(adminService.goods(query));
    }

    @GetMapping("/goods/{id}")
    public ApiResponse<AdminGoodsDetailVO> goodsDetail(@PathVariable @Positive(message = "商品ID无效") Long id) {
        return ApiResponse.success(adminConsoleService.goodsDetail(id));
    }

    @PutMapping("/goods/{id}/audit")
    public ApiResponse<AdminGoodsVO> auditGoods(
            @PathVariable @Positive(message = "商品ID无效") Long id,
            @Valid @RequestBody GoodsAuditRequest request
    ) {
        return ApiResponse.success("商品审核完成", adminService.auditGoods(id, request));
    }

    @PutMapping("/goods/{id}")
    public ApiResponse<AdminGoodsVO> updateGoods(
            @PathVariable @Positive(message = "商品ID无效") Long id,
            @Valid @RequestBody GoodsUpdateRequest request
    ) {
        return ApiResponse.success("商品修改成功",
                adminService.updateGoods(SecurityUtils.currentUserId(), id, request));
    }

    @PutMapping("/goods/{id}/status")
    public ApiResponse<AdminGoodsVO> updateGoodsStatus(
            @PathVariable @Positive(message = "商品ID无效") Long id,
            @Valid @RequestBody AdminGoodsStatusRequest request
    ) {
        return ApiResponse.success("商品状态已更新", adminService.updateGoodsStatus(id, request.status()));
    }

    @DeleteMapping("/goods/{id}")
    public ApiResponse<Void> deleteGoods(@PathVariable @Positive(message = "商品ID无效") Long id) {
        adminService.deleteGoods(id);
        return ApiResponse.success("违规商品已删除", null);
    }

    @GetMapping("/reports")
    public ApiResponse<PageVO<AdminReportVO>> reports(@Valid AdminListQuery query) {
        return ApiResponse.success(adminService.reports(query));
    }

    @PutMapping("/reports/{id}/handle")
    public ApiResponse<AdminReportVO> handleReport(
            @PathVariable @Positive(message = "举报ID无效") Long id,
            @Valid @RequestBody ReportHandleRequest request
    ) {
        return ApiResponse.success("举报处理完成",
                adminService.handleReport(SecurityUtils.currentUserId(), id, request));
    }

    @GetMapping("/statistics")
    public ApiResponse<AdminStatisticsVO> statistics() {
        return ApiResponse.success(adminService.statistics());
    }

    @GetMapping("/dashboard")
    public ApiResponse<AdminDashboardVO> dashboard() {
        return ApiResponse.success(adminConsoleService.dashboard());
    }

    @GetMapping("/orders")
    public ApiResponse<PageVO<AdminOrderVO>> orders(@Valid AdminListQuery query) {
        return ApiResponse.success(adminService.orders(query));
    }

    @GetMapping("/orders/{id}")
    public ApiResponse<AdminOrderVO> orderDetail(@PathVariable @Positive(message = "订单ID无效") Long id) {
        return ApiResponse.success(adminConsoleService.orderDetail(id));
    }

    @GetMapping("/admins")
    public ApiResponse<PageVO<AdminUserVO>> administrators(@Valid AdminListQuery query) {
        return ApiResponse.success(adminConsoleService.administrators(query));
    }

    @PutMapping("/admins/{id}/status")
    public ApiResponse<AdminUserVO> updateAdministratorStatus(
            @PathVariable @Positive(message = "管理员ID无效") Long id,
            @Valid @RequestBody AdminUserStatusRequest request
    ) {
        return ApiResponse.success("管理员状态已更新",
                adminConsoleService.updateAdministratorStatus(SecurityUtils.currentUserId(), id, request.enabled()));
    }

    @GetMapping("/notices")
    public ApiResponse<PageVO<AdminNoticeVO>> notices(@Valid AdminListQuery query) {
        return ApiResponse.success(adminConsoleService.notices(query));
    }

    @PostMapping("/notices")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<AdminNoticeVO> createNotice(@Valid @RequestBody AdminNoticeRequest request) {
        return ApiResponse.created("公告创建成功", adminConsoleService.createNotice(SecurityUtils.currentUserId(), request));
    }

    @PutMapping("/notices/{id}")
    public ApiResponse<AdminNoticeVO> updateNotice(
            @PathVariable @Positive(message = "公告ID无效") Long id,
            @Valid @RequestBody AdminNoticeRequest request
    ) {
        return ApiResponse.success("公告更新成功", adminConsoleService.updateNotice(SecurityUtils.currentUserId(), id, request));
    }

    @DeleteMapping("/notices/{id}")
    public ApiResponse<Void> deleteNotice(@PathVariable @Positive(message = "公告ID无效") Long id) {
        adminConsoleService.deleteNotice(SecurityUtils.currentUserId(), id);
        return ApiResponse.success("公告删除成功", null);
    }

    @GetMapping("/logs")
    public ApiResponse<PageVO<AdminOperationLogVO>> operationLogs(@Valid AdminListQuery query) {
        return ApiResponse.success(adminConsoleService.operationLogs(query));
    }

    @GetMapping("/categories")
    public ApiResponse<java.util.List<AdminCategoryVO>> categories() {
        return ApiResponse.success(adminService.categories());
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<AdminCategoryVO> createCategory(@Valid @RequestBody AdminCategoryRequest request) {
        return ApiResponse.created("分类创建成功", adminService.createCategory(request));
    }

    @PutMapping("/categories/{id}")
    public ApiResponse<AdminCategoryVO> updateCategory(
            @PathVariable @Positive(message = "分类ID无效") Long id,
            @Valid @RequestBody AdminCategoryRequest request
    ) {
        return ApiResponse.success("分类更新成功", adminService.updateCategory(id, request));
    }

    @DeleteMapping("/categories/{id}")
    public ApiResponse<Void> deleteCategory(@PathVariable @Positive(message = "分类ID无效") Long id) {
        adminService.deleteCategory(id);
        return ApiResponse.success("分类删除成功", null);
    }

    @GetMapping("/reviews")
    public ApiResponse<PageVO<ReviewVO>> reviews(@Valid ReviewListQuery query) {
        return ApiResponse.success(reviewService.listAll(query));
    }

    @DeleteMapping("/reviews/{id}")
    public ApiResponse<Void> deleteReview(@PathVariable @Positive(message = "评价ID无效") Long id) {
        reviewService.delete(id);
        operationLogService.record(SecurityUtils.currentUserId(), "REVIEW", "DELETE", "REVIEW", String.valueOf(id), "删除违规评价");
        return ApiResponse.success("评价已删除", null);
    }

    @GetMapping("/settings")
    public ApiResponse<AdminSystemSettingsVO> settings() {
        return ApiResponse.success(new AdminSystemSettingsVO(
                platformName, true, true, 5,
                java.util.Arrays.stream(allowedOrigins.split(",")).map(String::trim).toList(),
                rateLimitEnabled));
    }
}
