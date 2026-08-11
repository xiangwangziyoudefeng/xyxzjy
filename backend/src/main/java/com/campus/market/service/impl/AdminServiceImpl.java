package com.campus.market.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.market.common.PageVO;
import com.campus.market.dto.AdminListQuery;
import com.campus.market.dto.AdminCategoryRequest;
import com.campus.market.dto.GoodsAuditRequest;
import com.campus.market.dto.GoodsUpdateRequest;
import com.campus.market.dto.ReportHandleRequest;
import com.campus.market.entity.Goods;
import com.campus.market.entity.Category;
import com.campus.market.entity.GoodsImage;
import com.campus.market.entity.Order;
import com.campus.market.entity.Report;
import com.campus.market.entity.User;
import com.campus.market.exception.BusinessException;
import com.campus.market.mapper.GoodsImageMapper;
import com.campus.market.mapper.CategoryMapper;
import com.campus.market.mapper.GoodsMapper;
import com.campus.market.mapper.OrderMapper;
import com.campus.market.mapper.ReportMapper;
import com.campus.market.mapper.UserMapper;
import com.campus.market.service.AdminService;
import com.campus.market.service.AdminOperationLogService;
import com.campus.market.service.GoodsDetailCacheService;
import com.campus.market.service.GoodsListCacheService;
import com.campus.market.service.ImageStorageService;
import com.campus.market.vo.AdminGoodsVO;
import com.campus.market.vo.AdminCategoryVO;
import com.campus.market.vo.AdminOrderVO;
import com.campus.market.vo.AdminReportVO;
import com.campus.market.vo.AdminStatisticsVO;
import com.campus.market.vo.AdminUserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import com.campus.market.security.SecurityUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.LinkedHashSet;

/**
 * Transactional administration operations and read models.
 */
@Service
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService {

    private static final String DEFAULT_COVER = "/uploads/default-goods.svg";

    private static final Set<String> GOODS_STATUSES = Set.of(
            "PENDING", "ON_SALE", "REJECTED", "RESERVED", "SOLD", "OFF_SHELF");
    private static final Set<String> REPORT_STATUSES = Set.of("PENDING", "RESOLVED", "REJECTED");

    private final UserMapper userMapper;
    private final CategoryMapper categoryMapper;
    private final GoodsMapper goodsMapper;
    private final GoodsImageMapper goodsImageMapper;
    private final OrderMapper orderMapper;
    private final ReportMapper reportMapper;
    private final GoodsDetailCacheService goodsDetailCacheService;
    private final GoodsListCacheService goodsListCacheService;
    private final ImageStorageService imageStorageService;
    private final AdminOperationLogService operationLogService;

    @Override
    @Transactional(readOnly = true)
    public PageVO<AdminUserVO> users(AdminListQuery query) {
        var wrapper = Wrappers.<User>lambdaQuery();
        if (hasText(query.getKeyword())) {
            String keyword = query.getKeyword().trim();
            wrapper.and(filter -> filter.like(User::getUsername, keyword)
                    .or().like(User::getNickname, keyword)
                    .or().like(User::getEmail, keyword)
                    .or().like(User::getSchool, keyword));
        }
        if (hasText(query.getStatus())) {
            String status = query.getStatus().trim().toUpperCase();
            if (!Set.of("ENABLED", "DISABLED").contains(status)) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "用户状态仅支持ENABLED或DISABLED");
            }
            wrapper.eq(User::getStatus, "ENABLED".equals(status) ? 1 : 0);
        }
        if (hasText(query.getRole())) {
            String role = normalizeStatus(query.getRole(), Set.of("USER", "ADMIN"), "用户角色不正确");
            wrapper.eq(User::getRole, role);
        }
        applyDateRange(query, wrapper, User::getCreateTime);
        wrapper.orderByDesc(User::getCreateTime, User::getId);
        IPage<User> result = userMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper);
        return PageVO.of(result.getRecords().stream().map(this::toAdminUser).toList(),
                result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override
    @Transactional
    public AdminUserVO updateUserStatus(Long administratorId, Long userId, boolean enabled) {
        User user = requireUser(userId);
        if (administratorId.equals(userId)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "不能修改当前管理员自己的状态");
        }
        if ("ADMIN".equals(user.getRole())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "不能通过用户管理接口禁用管理员账号");
        }
        userMapper.update(null, Wrappers.<User>lambdaUpdate()
                .eq(User::getId, userId)
                .set(User::getStatus, enabled ? 1 : 0)
                .set(User::getUpdateTime, LocalDateTime.now()));
        operationLogService.record(administratorId, "USER", enabled ? "ENABLE" : "DISABLE", "USER",
                String.valueOf(userId), "用户账号状态变更：" + user.getUsername());
        return toAdminUser(requireUser(userId));
    }

    @Override
    @Transactional(readOnly = true)
    public PageVO<AdminGoodsVO> goods(AdminListQuery query) {
        var wrapper = Wrappers.<Goods>lambdaQuery();
        if (hasText(query.getKeyword())) {
            String keyword = query.getKeyword().trim();
            wrapper.and(filter -> filter.like(Goods::getTitle, keyword)
                    .or().like(Goods::getDescription, keyword));
        }
        if (hasText(query.getStatus())) {
            String status = normalizeStatus(query.getStatus(), GOODS_STATUSES, "商品状态不正确");
            wrapper.eq(Goods::getStatus, status);
        }
        if (query.getCategoryId() != null) wrapper.eq(Goods::getCategoryId, query.getCategoryId());
        if (hasText(query.getSellerKeyword())) {
            String keyword = query.getSellerKeyword().trim();
            List<Long> sellerIds = userMapper.selectList(Wrappers.<User>lambdaQuery()
                    .and(value -> value.like(User::getUsername, keyword).or().like(User::getNickname, keyword)))
                    .stream().map(User::getId).toList();
            if (sellerIds.isEmpty()) wrapper.eq(Goods::getSellerId, -1L); else wrapper.in(Goods::getSellerId, sellerIds);
        }
        applyDateRange(query, wrapper, Goods::getCreateTime);
        wrapper.orderByDesc(Goods::getCreateTime, Goods::getId);
        IPage<Goods> result = goodsMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper);
        List<Goods> records = result.getRecords();
        Map<Long, User> sellers = loadUsers(records.stream().map(Goods::getSellerId).distinct().toList());
        Map<Long, String> covers = loadCovers(records.stream().map(Goods::getId).toList());
        List<AdminGoodsVO> values = records.stream()
                .map(goods -> toAdminGoods(goods, sellers.get(goods.getSellerId()), covers.get(goods.getId())))
                .toList();
        return PageVO.of(values, result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override
    @Transactional
    public AdminGoodsVO auditGoods(Long goodsId, GoodsAuditRequest request) {
        Goods goods = requireGoods(goodsId);
        if (Set.of("RESERVED", "SOLD").contains(goods.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "交易中的商品不能变更审核状态");
        }
        String target = "APPROVED".equals(request.decision()) ? "ON_SALE" : "REJECTED";
        goodsMapper.update(null, Wrappers.<Goods>lambdaUpdate()
                .eq(Goods::getId, goodsId)
                .set(Goods::getStatus, target)
                .set(Goods::getUpdateTime, LocalDateTime.now()));
        Goods updated = requireGoods(goodsId);
        goodsDetailCacheService.evictAfterCommit(goodsId);
        goodsListCacheService.invalidateAfterCommit();
        operationLogService.record(SecurityUtils.currentUserId(), "GOODS", "APPROVED".equals(request.decision()) ? "APPROVE" : "REJECT",
                "GOODS", String.valueOf(goodsId), "商品审核：" + goods.getTitle());
        User seller = requireUser(updated.getSellerId());
        return toAdminGoods(updated, seller, loadCovers(List.of(goodsId)).get(goodsId));
    }

    @Override
    @Transactional
    public AdminGoodsVO updateGoods(Long administratorId, Long goodsId, GoodsUpdateRequest request) {
        Goods goods = requireGoods(goodsId);
        Category category = requireCategory(request.categoryId());
        if (!Integer.valueOf(1).equals(category.getStatus())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "商品分类已停用");
        }

        List<String> oldReferences = goodsImageMapper.selectList(Wrappers.<GoodsImage>lambdaQuery()
                        .eq(GoodsImage::getGoodsId, goodsId)
                        .orderByAsc(GoodsImage::getSortOrder, GoodsImage::getId))
                .stream().map(GoodsImage::getImageUrl).toList();
        List<String> normalizedReferences = request.images().stream()
                .map(imageStorageService::normalizeReference)
                .toList();

        goodsMapper.update(null, Wrappers.<Goods>lambdaUpdate()
                .eq(Goods::getId, goodsId)
                .set(Goods::getTitle, request.title().trim())
                .set(Goods::getDescription, request.description().trim())
                .set(Goods::getPrice, request.price())
                .set(Goods::getCategoryId, request.categoryId())
                .set(Goods::getUpdateTime, LocalDateTime.now()));

        goodsImageMapper.delete(Wrappers.<GoodsImage>lambdaQuery().eq(GoodsImage::getGoodsId, goodsId));
        for (int index = 0; index < normalizedReferences.size(); index++) {
            GoodsImage image = new GoodsImage();
            image.setGoodsId(goodsId);
            image.setImageUrl(normalizedReferences.get(index));
            image.setSortOrder(index + 1);
            goodsImageMapper.insert(image);
        }

        Set<String> retained = normalizedReferences.stream()
                .map(this::canonicalStoredReference)
                .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));
        Set<String> referencesUsedByOtherGoods = goodsImageMapper.selectList(Wrappers.<GoodsImage>lambdaQuery()
                        .ne(GoodsImage::getGoodsId, goodsId))
                .stream().map(GoodsImage::getImageUrl).map(this::canonicalStoredReference)
                .collect(java.util.stream.Collectors.toSet());
        List<String> removableReferences = oldReferences.stream()
                .filter(reference -> !retained.contains(canonicalStoredReference(reference)))
                .filter(reference -> !referencesUsedByOtherGoods.contains(canonicalStoredReference(reference)))
                .toList();

        goodsDetailCacheService.evictAfterCommit(goodsId);
        goodsListCacheService.invalidateAfterCommit();
        deleteObjectsAfterCommit(removableReferences);
        operationLogService.record(administratorId, "GOODS", "UPDATE", "GOODS", String.valueOf(goodsId),
                "编辑商品：" + goods.getTitle());

        Goods updated = requireGoods(goodsId);
        return toAdminGoods(updated, requireUser(updated.getSellerId()), loadCovers(List.of(goodsId)).get(goodsId));
    }

    @Override
    @Transactional
    public AdminGoodsVO updateGoodsStatus(Long goodsId, String status) {
        Goods goods = requireGoods(goodsId);
        if (Set.of("RESERVED", "SOLD").contains(goods.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "交易中或已售商品不能由管理员直接上下架");
        }
        String target = normalizeStatus(status, Set.of("ON_SALE", "OFF_SHELF"), "管理员仅可上架或下架商品");
        goodsMapper.update(null, Wrappers.<Goods>lambdaUpdate().eq(Goods::getId, goodsId)
                .set(Goods::getStatus, target).set(Goods::getUpdateTime, LocalDateTime.now()));
        goodsDetailCacheService.evictAfterCommit(goodsId);
        goodsListCacheService.invalidateAfterCommit();
        operationLogService.record(SecurityUtils.currentUserId(), "GOODS", "ON_SALE".equals(target) ? "RESTORE" : "OFF_SHELF",
                "GOODS", String.valueOf(goodsId), "商品状态变更：" + goods.getTitle());
        Goods updated = requireGoods(goodsId);
        return toAdminGoods(updated, requireUser(updated.getSellerId()), loadCovers(List.of(goodsId)).get(goodsId));
    }

    @Override
    @Transactional
    public void deleteGoods(Long goodsId) {
        Goods goods = requireGoods(goodsId);
        if ("RESERVED".equals(goods.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "存在进行中订单的商品不能删除");
        }
        List<String> imageReferences = goodsImageMapper.selectList(Wrappers.<GoodsImage>lambdaQuery()
                        .eq(GoodsImage::getGoodsId, goodsId)).stream().map(GoodsImage::getImageUrl).toList();
        goodsImageMapper.delete(Wrappers.<GoodsImage>lambdaQuery().eq(GoodsImage::getGoodsId, goodsId));
        if (goodsMapper.deleteById(goodsId) == 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "商品状态已变化，请刷新后重试");
        }
        goodsDetailCacheService.evictAfterCommit(goodsId);
        goodsListCacheService.invalidateAfterCommit();
        deleteObjectsAfterCommit(unreferencedByOtherGoods(goodsId, imageReferences));
        operationLogService.record(SecurityUtils.currentUserId(), "GOODS", "DELETE", "GOODS", String.valueOf(goodsId), "删除违规商品：" + goods.getTitle());
    }

    @Override
    @Transactional(readOnly = true)
    public PageVO<AdminReportVO> reports(AdminListQuery query) {
        var wrapper = Wrappers.<Report>lambdaQuery();
        if (hasText(query.getKeyword())) {
            String keyword = query.getKeyword().trim();
            wrapper.and(filter -> filter.like(Report::getReason, keyword)
                    .or().like(Report::getDescription, keyword));
        }
        if (hasText(query.getStatus())) {
            wrapper.eq(Report::getStatus,
                    normalizeStatus(query.getStatus(), REPORT_STATUSES, "举报状态不正确"));
        }
        wrapper.orderByAsc(Report::getStatus).orderByDesc(Report::getCreateTime, Report::getId);
        IPage<Report> result = reportMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper);
        List<Report> records = result.getRecords();
        List<Long> userIds = records.stream()
                .flatMap(report -> java.util.stream.Stream.of(
                        report.getReporterId(), report.getReportedUserId(), report.getHandlerId()))
                .filter(java.util.Objects::nonNull).distinct().toList();
        Map<Long, User> users = loadUsers(userIds);
        List<Long> goodsIds = records.stream().map(Report::getGoodsId)
                .filter(java.util.Objects::nonNull).distinct().toList();
        Map<Long, Goods> goods = new HashMap<>();
        if (!goodsIds.isEmpty()) {
            goodsMapper.selectByIds(goodsIds).forEach(item -> goods.put(item.getId(), item));
        }
        List<AdminReportVO> values = records.stream().map(report -> toAdminReport(report, users, goods)).toList();
        return PageVO.of(values, result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override
    @Transactional
    public AdminReportVO handleReport(Long administratorId, Long reportId, ReportHandleRequest request) {
        Report report = requireReport(reportId);
        if (!"PENDING".equals(report.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "该举报已经处理");
        }
        LocalDateTime now = LocalDateTime.now();
        int updated = reportMapper.update(null, Wrappers.<Report>lambdaUpdate()
                .eq(Report::getId, reportId)
                .eq(Report::getStatus, "PENDING")
                .set(Report::getStatus, request.status())
                .set(Report::getHandlerId, administratorId)
                .set(Report::getHandleResult, request.handleResult().trim())
                .set(Report::getHandleTime, now)
                .set(Report::getUpdateTime, now));
        if (updated == 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "举报状态已变化，请刷新后重试");
        }
        Report handled = requireReport(reportId);
        operationLogService.record(administratorId, "REPORT", "RESOLVED".equals(request.status()) ? "RESOLVE" : "REJECT",
                "REPORT", String.valueOf(reportId), request.handleResult().trim());
        Map<Long, User> users = loadUsers(java.util.stream.Stream.of(
                handled.getReporterId(), handled.getReportedUserId(), handled.getHandlerId())
                .filter(java.util.Objects::nonNull).distinct().toList());
        Map<Long, Goods> goods = new HashMap<>();
        if (handled.getGoodsId() != null) {
            Goods target = goodsMapper.selectById(handled.getGoodsId());
            if (target != null) goods.put(target.getId(), target);
        }
        return toAdminReport(handled, users, goods);
    }

    @Override
    @Transactional(readOnly = true)
    public AdminStatisticsVO statistics() {
        LocalDateTime today = LocalDate.now().atStartOfDay();
        return new AdminStatisticsVO(
                userMapper.selectCount(null),
                goodsMapper.selectCount(null),
                goodsMapper.selectCount(Wrappers.<Goods>lambdaQuery().eq(Goods::getStatus, "ON_SALE")),
                goodsMapper.selectCount(Wrappers.<Goods>lambdaQuery().eq(Goods::getStatus, "SOLD")),
                goodsMapper.selectCount(Wrappers.<Goods>lambdaQuery().eq(Goods::getStatus, "PENDING")),
                orderMapper.selectCount(null),
                orderMapper.selectCount(Wrappers.<Order>lambdaQuery().eq(Order::getStatus, "FINISHED")),
                orderMapper.selectFinishedOrderAmount(),
                reportMapper.selectCount(Wrappers.<Report>lambdaQuery().eq(Report::getStatus, "PENDING")),
                userMapper.selectCount(Wrappers.<User>lambdaQuery().ge(User::getCreateTime, today)),
                goodsMapper.selectCount(Wrappers.<Goods>lambdaQuery().ge(Goods::getCreateTime, today)));
    }

    @Override
    @Transactional(readOnly = true)
    public PageVO<AdminOrderVO> orders(AdminListQuery query) {
        var wrapper = Wrappers.<Order>lambdaQuery();
        if (hasText(query.getKeyword())) {
            String keyword = query.getKeyword().trim();
            wrapper.and(filter -> filter.like(Order::getOrderNo, keyword)
                    .or().like(Order::getGoodsTitle, keyword));
        }
        if (hasText(query.getStatus())) {
            String status = normalizeStatus(query.getStatus(),
                    Set.of("WAIT_CONFIRM", "TRADING", "FINISHED", "CANCEL"), "订单状态不正确");
            wrapper.eq(Order::getStatus, status);
        }
        applyDateRange(query, wrapper, Order::getCreateTime);
        applyOrderPartyFilter(query.getBuyerKeyword(), true, wrapper);
        applyOrderPartyFilter(query.getSellerKeyword(), false, wrapper);
        wrapper.orderByDesc(Order::getCreateTime, Order::getId);
        IPage<Order> result = orderMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper);
        List<Order> records = result.getRecords();
        List<Long> userIds = records.stream()
                .flatMap(order -> java.util.stream.Stream.of(order.getBuyerId(), order.getSellerId()))
                .distinct().toList();
        Map<Long, User> users = loadUsers(userIds);
        List<AdminOrderVO> values = records.stream().map(order -> toAdminOrder(order, users)).toList();
        return PageVO.of(values, result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override
    @Transactional(readOnly = true)
    public List<AdminCategoryVO> categories() {
        return categoryMapper.selectList(Wrappers.<Category>lambdaQuery()
                        .orderByAsc(Category::getSortOrder, Category::getId))
                .stream().map(this::toAdminCategory).toList();
    }

    @Override
    @Transactional
    public AdminCategoryVO createCategory(AdminCategoryRequest request) {
        ensureCategoryNameAvailable(request.name(), null);
        Category category = new Category();
        category.setName(request.name().trim());
        category.setSortOrder(request.sortOrder());
        category.setStatus(request.enabled() ? 1 : 0);
        categoryMapper.insert(category);
        operationLogService.record(SecurityUtils.currentUserId(), "CATEGORY", "CREATE", "CATEGORY", String.valueOf(category.getId()), "新增分类：" + category.getName());
        return toAdminCategory(categoryMapper.selectById(category.getId()));
    }

    @Override
    @Transactional
    public AdminCategoryVO updateCategory(Long categoryId, AdminCategoryRequest request) {
        requireCategory(categoryId);
        ensureCategoryNameAvailable(request.name(), categoryId);
        categoryMapper.update(null, Wrappers.<Category>lambdaUpdate()
                .eq(Category::getId, categoryId)
                .set(Category::getName, request.name().trim())
                .set(Category::getSortOrder, request.sortOrder())
                .set(Category::getStatus, request.enabled() ? 1 : 0)
                .set(Category::getUpdateTime, LocalDateTime.now()));
        operationLogService.record(SecurityUtils.currentUserId(), "CATEGORY", "UPDATE", "CATEGORY", String.valueOf(categoryId), "编辑分类：" + request.name().trim());
        return toAdminCategory(requireCategory(categoryId));
    }

    @Override
    @Transactional
    public void deleteCategory(Long categoryId) {
        requireCategory(categoryId);
        long goodsCount = goodsMapper.selectCount(Wrappers.<Goods>lambdaQuery()
                .eq(Goods::getCategoryId, categoryId));
        if (goodsCount > 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "该分类下仍有商品，请先停用分类");
        }
        categoryMapper.deleteById(categoryId);
        operationLogService.record(SecurityUtils.currentUserId(), "CATEGORY", "DELETE", "CATEGORY", String.valueOf(categoryId), "删除分类");
    }

    private User requireUser(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) throw new BusinessException(HttpStatus.NOT_FOUND, "用户不存在");
        return user;
    }

    private Goods requireGoods(Long id) {
        Goods goods = goodsMapper.selectById(id);
        if (goods == null) throw new BusinessException(HttpStatus.NOT_FOUND, "商品不存在");
        return goods;
    }

    private Category requireCategory(Long id) {
        Category category = categoryMapper.selectById(id);
        if (category == null) throw new BusinessException(HttpStatus.NOT_FOUND, "分类不存在");
        return category;
    }

    private void ensureCategoryNameAvailable(String name, Long excludedId) {
        var wrapper = Wrappers.<Category>lambdaQuery().eq(Category::getName, name.trim());
        if (excludedId != null) wrapper.ne(Category::getId, excludedId);
        if (categoryMapper.selectCount(wrapper) > 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "分类名称已存在");
        }
    }

    private Report requireReport(Long id) {
        Report report = reportMapper.selectById(id);
        if (report == null) throw new BusinessException(HttpStatus.NOT_FOUND, "举报不存在");
        return report;
    }

    private Map<Long, User> loadUsers(List<Long> ids) {
        Map<Long, User> values = new HashMap<>();
        if (!ids.isEmpty()) userMapper.selectByIds(ids).forEach(user -> values.put(user.getId(), user));
        return values;
    }

    private Map<Long, String> loadCovers(List<Long> goodsIds) {
        Map<Long, String> covers = new LinkedHashMap<>();
        if (!goodsIds.isEmpty()) {
            goodsImageMapper.selectList(Wrappers.<GoodsImage>lambdaQuery()
                            .in(GoodsImage::getGoodsId, goodsIds)
                            .orderByAsc(GoodsImage::getSortOrder, GoodsImage::getId))
                    .forEach(image -> covers.putIfAbsent(image.getGoodsId(),
                            imageStorageService.toPublicUrl(image.getImageUrl())));
        }
        return covers;
    }

    private AdminUserVO toAdminUser(User user) {
        return new AdminUserVO(String.valueOf(user.getId()), user.getUsername(), user.getNickname(),
                user.getSchool(), user.getEmail(), user.getAvatarUrl(), user.getRole(), Integer.valueOf(1).equals(user.getStatus()),
                user.getLastLoginTime(), user.getCreateTime());
    }

    private AdminGoodsVO toAdminGoods(Goods goods, User seller, String cover) {
        return new AdminGoodsVO(String.valueOf(goods.getId()), goods.getTitle(), goods.getPrice(),
                goods.getStatus(), cover == null || cover.isBlank() ? DEFAULT_COVER : cover,
                String.valueOf(goods.getSellerId()),
                seller == null ? "未知用户" : seller.getNickname(), goods.getCreateTime());
    }

    private AdminOrderVO toAdminOrder(Order order, Map<Long, User> users) {
        User buyer = users.get(order.getBuyerId());
        User seller = users.get(order.getSellerId());
        String cover = order.getGoodsCover();
        return new AdminOrderVO(String.valueOf(order.getId()), order.getOrderNo(),
                String.valueOf(order.getGoodsId()), order.getGoodsTitle(),
                cover == null || cover.isBlank() ? DEFAULT_COVER : cover,
                order.getAmount(), order.getStatus(), String.valueOf(order.getBuyerId()),
                buyer == null ? "未知用户" : buyer.getNickname(), String.valueOf(order.getSellerId()),
                seller == null ? "未知用户" : seller.getNickname(), order.getCreateTime(),
                order.getFinishTime(), order.getCancelTime());
    }

    private AdminCategoryVO toAdminCategory(Category category) {
        long goodsCount = goodsMapper.selectCount(Wrappers.<Goods>lambdaQuery()
                .eq(Goods::getCategoryId, category.getId()));
        return new AdminCategoryVO(String.valueOf(category.getId()), category.getName(),
                category.getSortOrder(), Integer.valueOf(1).equals(category.getStatus()),
                goodsCount, category.getCreateTime());
    }

    private AdminReportVO toAdminReport(Report report, Map<Long, User> users, Map<Long, Goods> goods) {
        User reporter = users.get(report.getReporterId());
        User reportedUser = users.get(report.getReportedUserId());
        Goods targetGoods = goods.get(report.getGoodsId());
        return new AdminReportVO(
                String.valueOf(report.getId()),
                stringId(report.getReporterId()), reporter == null ? null : reporter.getNickname(),
                stringId(report.getReportedUserId()), reportedUser == null ? null : reportedUser.getNickname(),
                stringId(report.getGoodsId()), targetGoods == null ? null : targetGoods.getTitle(),
                report.getReason(), report.getDescription(), report.getStatus(), stringId(report.getHandlerId()),
                users.get(report.getHandlerId()) == null ? null : users.get(report.getHandlerId()).getNickname(),
                report.getHandleResult(), report.getHandleTime(), report.getCreateTime());
    }

    private String normalizeStatus(String value, Set<String> allowed, String error) {
        String status = value.trim().toUpperCase();
        if (!allowed.contains(status)) throw new BusinessException(HttpStatus.BAD_REQUEST, error);
        return status;
    }

    private String canonicalStoredReference(String reference) {
        try {
            return imageStorageService.normalizeReference(reference);
        } catch (BusinessException exception) {
            return reference == null ? "" : reference.trim();
        }
    }

    private String stringId(Long value) {
        return value == null ? null : String.valueOf(value);
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private <T> void applyDateRange(AdminListQuery query,
                                    com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<T> wrapper,
                                    com.baomidou.mybatisplus.core.toolkit.support.SFunction<T, LocalDateTime> column) {
        if (query.getStartDate() != null) wrapper.ge(column, query.getStartDate().atStartOfDay());
        if (query.getEndDate() != null) wrapper.lt(column, query.getEndDate().plusDays(1).atStartOfDay());
    }

    private void applyOrderPartyFilter(String keyword, boolean buyer,
                                       com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Order> wrapper) {
        if (!hasText(keyword)) return;
        String value = keyword.trim();
        List<Long> ids = userMapper.selectList(Wrappers.<User>lambdaQuery()
                .and(filter -> filter.like(User::getUsername, value).or().like(User::getNickname, value)))
                .stream().map(User::getId).toList();
        if (ids.isEmpty()) {
            if (buyer) wrapper.eq(Order::getBuyerId, -1L); else wrapper.eq(Order::getSellerId, -1L);
        } else if (buyer) wrapper.in(Order::getBuyerId, ids); else wrapper.in(Order::getSellerId, ids);
    }

    private void deleteObjectsAfterCommit(List<String> references) {
        if (references.isEmpty()) return;
        Runnable cleanup = () -> imageStorageService.deleteManagedObjects(references);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() { cleanup.run(); }
            });
        } else cleanup.run();
    }

    private List<String> unreferencedByOtherGoods(Long goodsId, List<String> candidates) {
        if (candidates.isEmpty()) {
            return List.of();
        }
        Set<String> referencesUsedByOtherGoods = goodsImageMapper.selectList(
                        Wrappers.<GoodsImage>lambdaQuery().ne(GoodsImage::getGoodsId, goodsId))
                .stream()
                .map(GoodsImage::getImageUrl)
                .map(this::canonicalStoredReference)
                .collect(java.util.stream.Collectors.toSet());
        return candidates.stream()
                .filter(reference -> !referencesUsedByOtherGoods.contains(canonicalStoredReference(reference)))
                .toList();
    }
}
