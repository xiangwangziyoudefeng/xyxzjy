package com.campus.market.service;

import com.campus.market.common.PageVO;
import com.campus.market.dto.AdminListQuery;
import com.campus.market.dto.AdminCategoryRequest;
import com.campus.market.dto.GoodsAuditRequest;
import com.campus.market.dto.GoodsUpdateRequest;
import com.campus.market.dto.ReportHandleRequest;
import com.campus.market.vo.AdminGoodsVO;
import com.campus.market.vo.AdminCategoryVO;
import com.campus.market.vo.AdminOrderVO;
import com.campus.market.vo.AdminReportVO;
import com.campus.market.vo.AdminStatisticsVO;
import com.campus.market.vo.AdminUserVO;

/**
 * Administration use cases protected by the ADMIN role.
 */
public interface AdminService {
    PageVO<AdminUserVO> users(AdminListQuery query);

    AdminUserVO updateUserStatus(Long administratorId, Long userId, boolean enabled);

    PageVO<AdminGoodsVO> goods(AdminListQuery query);

    AdminGoodsVO auditGoods(Long goodsId, GoodsAuditRequest request);

    AdminGoodsVO updateGoods(Long administratorId, Long goodsId, GoodsUpdateRequest request);

    AdminGoodsVO updateGoodsStatus(Long goodsId, String status);

    void deleteGoods(Long goodsId);

    PageVO<AdminReportVO> reports(AdminListQuery query);

    AdminReportVO handleReport(Long administratorId, Long reportId, ReportHandleRequest request);

    AdminStatisticsVO statistics();

    PageVO<AdminOrderVO> orders(AdminListQuery query);

    java.util.List<AdminCategoryVO> categories();

    AdminCategoryVO createCategory(AdminCategoryRequest request);

    AdminCategoryVO updateCategory(Long categoryId, AdminCategoryRequest request);

    void deleteCategory(Long categoryId);
}
