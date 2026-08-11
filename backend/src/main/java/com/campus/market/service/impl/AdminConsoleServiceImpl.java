package com.campus.market.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.market.common.PageVO;
import com.campus.market.dto.AdminListQuery;
import com.campus.market.dto.AdminNoticeRequest;
import com.campus.market.entity.*;
import com.campus.market.exception.BusinessException;
import com.campus.market.mapper.*;
import com.campus.market.service.AdminConsoleService;
import com.campus.market.service.AdminOperationLogService;
import com.campus.market.service.AdminService;
import com.campus.market.service.ImageStorageService;
import com.campus.market.vo.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminConsoleServiceImpl implements AdminConsoleService {
    private static final String DEFAULT_COVER = "/uploads/default-goods.svg";
    private static final Set<String> NOTICE_STATUSES = Set.of("DRAFT", "PUBLISHED", "OFFLINE");

    private final AdminService adminService;
    private final UserMapper userMapper;
    private final GoodsMapper goodsMapper;
    private final GoodsImageMapper goodsImageMapper;
    private final CategoryMapper categoryMapper;
    private final OrderMapper orderMapper;
    private final ReportMapper reportMapper;
    private final PlatformNoticeMapper noticeMapper;
    private final AdminOperationLogMapper operationLogMapper;
    private final ImageStorageService imageStorageService;
    private final AdminOperationLogService operationLogService;

    @Override
    @Transactional(readOnly = true)
    public AdminDashboardVO dashboard() {
        AdminStatisticsVO summary = adminService.statistics();
        LocalDate today = LocalDate.now();
        LocalDate firstDay = today.minusDays(6);
        LocalDateTime from = firstDay.atStartOfDay();
        List<User> recentUsers = userMapper.selectList(Wrappers.<User>lambdaQuery().ge(User::getCreateTime, from));
        List<Goods> recentGoods = goodsMapper.selectList(Wrappers.<Goods>lambdaQuery().ge(Goods::getCreateTime, from));
        Map<LocalDate, Long> usersByDay = recentUsers.stream().collect(Collectors.groupingBy(
                item -> item.getCreateTime().toLocalDate(), Collectors.counting()));
        Map<LocalDate, Long> goodsByDay = recentGoods.stream().collect(Collectors.groupingBy(
                item -> item.getCreateTime().toLocalDate(), Collectors.counting()));
        List<AdminDashboardVO.TrendPoint> userTrend = new ArrayList<>();
        List<AdminDashboardVO.TrendPoint> goodsTrend = new ArrayList<>();
        for (int index = 0; index < 7; index++) {
            LocalDate date = firstDay.plusDays(index);
            String label = date.format(DateTimeFormatter.ofPattern("MM-dd"));
            userTrend.add(new AdminDashboardVO.TrendPoint(label, usersByDay.getOrDefault(date, 0L)));
            goodsTrend.add(new AdminDashboardVO.TrendPoint(label, goodsByDay.getOrDefault(date, 0L)));
        }

        List<Goods> allGoods = goodsMapper.selectList(Wrappers.<Goods>lambdaQuery());
        Map<Long, Long> categoryCounts = allGoods.stream().collect(Collectors.groupingBy(Goods::getCategoryId, Collectors.counting()));
        List<AdminDashboardVO.MetricPoint> categoryDistribution = categoryMapper.selectList(
                        Wrappers.<Category>lambdaQuery().orderByAsc(Category::getSortOrder, Category::getId)).stream()
                .map(category -> new AdminDashboardVO.MetricPoint(category.getName(), categoryCounts.getOrDefault(category.getId(), 0L)))
                .toList();
        Map<String, Long> statusCounts = allGoods.stream().collect(Collectors.groupingBy(Goods::getStatus, Collectors.counting()));
        List<AdminDashboardVO.MetricPoint> statusDistribution = List.of(
                metric("待审核", statusCounts.get("PENDING")), metric("在售", statusCounts.get("ON_SALE")),
                metric("交易中", statusCounts.get("RESERVED")), metric("已售", statusCounts.get("SOLD")),
                metric("已下架", statusCounts.get("OFF_SHELF")), metric("已拒绝", statusCounts.get("REJECTED")));

        AdminListQuery small = new AdminListQuery();
        small.setPage(1); small.setSize(5);
        List<AdminUserVO> latestUsers = adminService.users(small).records();
        List<AdminGoodsVO> latestGoods = adminService.goods(small).records();
        AdminListQuery pending = new AdminListQuery();
        pending.setPage(1); pending.setSize(5); pending.setStatus("PENDING");
        List<AdminReportVO> pendingReports = adminService.reports(pending).records();
        List<AdminOrderVO> recentOrders = adminService.orders(small).records();
        return new AdminDashboardVO(summary, userTrend, goodsTrend, categoryDistribution, statusDistribution,
                latestUsers, latestGoods, pendingReports, recentOrders);
    }

    @Override
    @Transactional(readOnly = true)
    public AdminUserDetailVO userDetail(Long userId) {
        User user = requireUser(userId);
        long goodsCount = goodsMapper.selectCount(Wrappers.<Goods>lambdaQuery().eq(Goods::getSellerId, userId));
        long buying = orderMapper.selectCount(Wrappers.<Order>lambdaQuery().eq(Order::getBuyerId, userId));
        long selling = orderMapper.selectCount(Wrappers.<Order>lambdaQuery().eq(Order::getSellerId, userId));
        return new AdminUserDetailVO(toAdminUser(user), goodsCount, buying, selling);
    }

    @Override
    @Transactional(readOnly = true)
    public AdminGoodsDetailVO goodsDetail(Long goodsId) {
        Goods goods = goodsMapper.selectById(goodsId);
        if (goods == null) throw new BusinessException(HttpStatus.NOT_FOUND, "商品不存在");
        User seller = requireUser(goods.getSellerId());
        Category category = categoryMapper.selectById(goods.getCategoryId());
        List<String> images = goodsImageMapper.selectList(Wrappers.<GoodsImage>lambdaQuery()
                        .eq(GoodsImage::getGoodsId, goodsId).orderByAsc(GoodsImage::getSortOrder, GoodsImage::getId))
                .stream().map(GoodsImage::getImageUrl).map(imageStorageService::toPublicUrl).toList();
        if (images.isEmpty()) images = List.of(DEFAULT_COVER);
        return new AdminGoodsDetailVO(String.valueOf(goods.getId()), goods.getTitle(), goods.getDescription(),
                goods.getPrice(), goods.getStatus(), String.valueOf(goods.getCategoryId()),
                category == null ? "未知分类" : category.getName(), String.valueOf(seller.getId()),
                seller.getNickname(), seller.getUsername(), images.get(0), images, goods.getViewCount(),
                goods.getCreateTime(), goods.getUpdateTime());
    }

    @Override
    @Transactional(readOnly = true)
    public AdminOrderVO orderDetail(Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) throw new BusinessException(HttpStatus.NOT_FOUND, "订单不存在");
        Map<Long, User> users = loadUsers(List.of(order.getBuyerId(), order.getSellerId()));
        return toAdminOrder(order, users);
    }

    @Override
    @Transactional(readOnly = true)
    public PageVO<AdminUserVO> administrators(AdminListQuery query) {
        var wrapper = Wrappers.<User>lambdaQuery().eq(User::getRole, "ADMIN");
        if (hasText(query.getKeyword())) {
            String keyword = query.getKeyword().trim();
            wrapper.and(value -> value.like(User::getUsername, keyword).or().like(User::getNickname, keyword).or().like(User::getEmail, keyword));
        }
        if (hasText(query.getStatus())) wrapper.eq(User::getStatus, "ENABLED".equalsIgnoreCase(query.getStatus()) ? 1 : 0);
        wrapper.orderByDesc(User::getCreateTime, User::getId);
        IPage<User> result = userMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper);
        return PageVO.of(result.getRecords().stream().map(this::toAdminUser).toList(), result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override
    @Transactional
    public AdminUserVO updateAdministratorStatus(Long currentAdminId, Long adminId, boolean enabled) {
        if (currentAdminId.equals(adminId)) throw new BusinessException(HttpStatus.BAD_REQUEST, "不能修改当前管理员自己的状态");
        User admin = requireUser(adminId);
        if (!"ADMIN".equals(admin.getRole())) throw new BusinessException(HttpStatus.BAD_REQUEST, "目标账号不是管理员");
        userMapper.update(null, Wrappers.<User>lambdaUpdate().eq(User::getId, adminId).set(User::getStatus, enabled ? 1 : 0).set(User::getUpdateTime, LocalDateTime.now()));
        operationLogService.record(currentAdminId, "ADMIN", enabled ? "ENABLE" : "DISABLE", "USER", String.valueOf(adminId), "管理员账号状态变更");
        return toAdminUser(requireUser(adminId));
    }

    @Override
    @Transactional(readOnly = true)
    public PageVO<AdminNoticeVO> notices(AdminListQuery query) {
        var wrapper = Wrappers.<PlatformNotice>lambdaQuery();
        if (hasText(query.getKeyword())) wrapper.and(value -> value.like(PlatformNotice::getTitle, query.getKeyword().trim()).or().like(PlatformNotice::getContent, query.getKeyword().trim()));
        if (hasText(query.getStatus())) wrapper.eq(PlatformNotice::getStatus, normalizeNoticeStatus(query.getStatus()));
        applyDates(query, wrapper, PlatformNotice::getCreateTime);
        wrapper.orderByDesc(PlatformNotice::getCreateTime, PlatformNotice::getId);
        IPage<PlatformNotice> result = noticeMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper);
        Map<Long, User> publishers = loadUsers(result.getRecords().stream().map(PlatformNotice::getPublisherId).distinct().toList());
        return PageVO.of(result.getRecords().stream().map(item -> toNotice(item, publishers.get(item.getPublisherId()))).toList(), result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override
    @Transactional
    public AdminNoticeVO createNotice(Long adminId, AdminNoticeRequest request) {
        PlatformNotice notice = new PlatformNotice();
        notice.setTitle(request.title().trim()); notice.setContent(request.content().trim());
        notice.setStatus(normalizeNoticeStatus(request.status())); notice.setPublisherId(adminId);
        if ("PUBLISHED".equals(notice.getStatus())) notice.setPublishTime(LocalDateTime.now());
        noticeMapper.insert(notice);
        operationLogService.record(adminId, "NOTICE", "CREATE", "NOTICE", String.valueOf(notice.getId()), "新增公告：" + notice.getTitle());
        return toNotice(noticeMapper.selectById(notice.getId()), requireUser(adminId));
    }

    @Override
    @Transactional
    public AdminNoticeVO updateNotice(Long adminId, Long noticeId, AdminNoticeRequest request) {
        PlatformNotice old = requireNotice(noticeId);
        String status = normalizeNoticeStatus(request.status());
        LocalDateTime publishTime = "PUBLISHED".equals(status) && !"PUBLISHED".equals(old.getStatus()) ? LocalDateTime.now() : old.getPublishTime();
        noticeMapper.update(null, Wrappers.<PlatformNotice>lambdaUpdate().eq(PlatformNotice::getId, noticeId)
                .set(PlatformNotice::getTitle, request.title().trim()).set(PlatformNotice::getContent, request.content().trim())
                .set(PlatformNotice::getStatus, status).set(PlatformNotice::getPublisherId, adminId)
                .set(PlatformNotice::getPublishTime, publishTime).set(PlatformNotice::getUpdateTime, LocalDateTime.now()));
        operationLogService.record(adminId, "NOTICE", "UPDATE", "NOTICE", String.valueOf(noticeId), "更新公告：" + request.title().trim());
        PlatformNotice updated = requireNotice(noticeId);
        return toNotice(updated, requireUser(updated.getPublisherId()));
    }

    @Override
    @Transactional
    public void deleteNotice(Long adminId, Long noticeId) {
        PlatformNotice notice = requireNotice(noticeId);
        noticeMapper.deleteById(noticeId);
        operationLogService.record(adminId, "NOTICE", "DELETE", "NOTICE", String.valueOf(noticeId), "删除公告：" + notice.getTitle());
    }

    @Override
    @Transactional(readOnly = true)
    public PageVO<AdminOperationLogVO> operationLogs(AdminListQuery query) {
        var wrapper = Wrappers.<AdminOperationLog>lambdaQuery();
        if (hasText(query.getKeyword())) {
            String keyword = query.getKeyword().trim();
            wrapper.and(value -> value.like(AdminOperationLog::getAction, keyword).or().like(AdminOperationLog::getDetail, keyword).or().like(AdminOperationLog::getTargetId, keyword));
        }
        if (hasText(query.getModule())) wrapper.eq(AdminOperationLog::getModule, query.getModule().trim().toUpperCase());
        applyDates(query, wrapper, AdminOperationLog::getCreateTime);
        wrapper.orderByDesc(AdminOperationLog::getCreateTime, AdminOperationLog::getId);
        IPage<AdminOperationLog> result = operationLogMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper);
        Map<Long, User> admins = loadUsers(result.getRecords().stream().map(AdminOperationLog::getAdminId).distinct().toList());
        List<AdminOperationLogVO> values = result.getRecords().stream().map(item -> {
            User admin = admins.get(item.getAdminId());
            return new AdminOperationLogVO(String.valueOf(item.getId()), String.valueOf(item.getAdminId()), admin == null ? "未知管理员" : admin.getNickname(),
                    item.getModule(), item.getAction(), item.getTargetType(), item.getTargetId(), item.getDetail(), item.getIpAddress(), item.getResult(), item.getCreateTime());
        }).toList();
        return PageVO.of(values, result.getTotal(), result.getCurrent(), result.getSize());
    }

    private <T> void applyDates(AdminListQuery query, com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<T> wrapper,
                                com.baomidou.mybatisplus.core.toolkit.support.SFunction<T, LocalDateTime> column) {
        if (query.getStartDate() != null) wrapper.ge(column, query.getStartDate().atStartOfDay());
        if (query.getEndDate() != null) wrapper.lt(column, query.getEndDate().plusDays(1).atStartOfDay());
    }

    private AdminDashboardVO.MetricPoint metric(String name, Long value) { return new AdminDashboardVO.MetricPoint(name, value == null ? 0 : value); }
    private User requireUser(Long id) { User user = userMapper.selectById(id); if (user == null) throw new BusinessException(HttpStatus.NOT_FOUND, "用户不存在"); return user; }
    private PlatformNotice requireNotice(Long id) { PlatformNotice notice = noticeMapper.selectById(id); if (notice == null) throw new BusinessException(HttpStatus.NOT_FOUND, "公告不存在"); return notice; }
    private String normalizeNoticeStatus(String status) { String value = status == null ? "DRAFT" : status.trim().toUpperCase(); if (!NOTICE_STATUSES.contains(value)) throw new BusinessException(HttpStatus.BAD_REQUEST, "公告状态不正确"); return value; }
    private boolean hasText(String value) { return value != null && !value.isBlank(); }
    private Map<Long, User> loadUsers(List<Long> ids) { if (ids.isEmpty()) return Map.of(); return userMapper.selectByIds(ids).stream().collect(Collectors.toMap(User::getId, Function.identity())); }
    private AdminUserVO toAdminUser(User user) { return new AdminUserVO(String.valueOf(user.getId()), user.getUsername(), user.getNickname(), user.getSchool(), user.getEmail(), user.getAvatarUrl(), user.getRole(), Integer.valueOf(1).equals(user.getStatus()), user.getLastLoginTime(), user.getCreateTime()); }
    private AdminNoticeVO toNotice(PlatformNotice notice, User publisher) { return new AdminNoticeVO(String.valueOf(notice.getId()), notice.getTitle(), notice.getContent(), notice.getStatus(), String.valueOf(notice.getPublisherId()), publisher == null ? "未知管理员" : publisher.getNickname(), notice.getPublishTime(), notice.getCreateTime(), notice.getUpdateTime()); }
    private AdminOrderVO toAdminOrder(Order order, Map<Long, User> users) { User buyer = users.get(order.getBuyerId()); User seller = users.get(order.getSellerId()); String cover = order.getGoodsCover(); return new AdminOrderVO(String.valueOf(order.getId()), order.getOrderNo(), String.valueOf(order.getGoodsId()), order.getGoodsTitle(), cover == null || cover.isBlank() ? DEFAULT_COVER : imageStorageService.toPublicUrl(cover), order.getAmount(), order.getStatus(), String.valueOf(order.getBuyerId()), buyer == null ? "未知用户" : buyer.getNickname(), String.valueOf(order.getSellerId()), seller == null ? "未知用户" : seller.getNickname(), order.getCreateTime(), order.getFinishTime(), order.getCancelTime()); }
}
