package com.campus.market.service;

import com.campus.market.common.PageVO;
import com.campus.market.dto.AdminListQuery;
import com.campus.market.dto.AdminNoticeRequest;
import com.campus.market.vo.AdminDashboardVO;
import com.campus.market.vo.AdminGoodsDetailVO;
import com.campus.market.vo.AdminNoticeVO;
import com.campus.market.vo.AdminOperationLogVO;
import com.campus.market.vo.AdminOrderVO;
import com.campus.market.vo.AdminUserDetailVO;
import com.campus.market.vo.AdminUserVO;

public interface AdminConsoleService {
    AdminDashboardVO dashboard();
    AdminUserDetailVO userDetail(Long userId);
    AdminGoodsDetailVO goodsDetail(Long goodsId);
    AdminOrderVO orderDetail(Long orderId);
    PageVO<AdminUserVO> administrators(AdminListQuery query);
    AdminUserVO updateAdministratorStatus(Long currentAdminId, Long adminId, boolean enabled);
    PageVO<AdminNoticeVO> notices(AdminListQuery query);
    AdminNoticeVO createNotice(Long adminId, AdminNoticeRequest request);
    AdminNoticeVO updateNotice(Long adminId, Long noticeId, AdminNoticeRequest request);
    void deleteNotice(Long adminId, Long noticeId);
    PageVO<AdminOperationLogVO> operationLogs(AdminListQuery query);
}
