package com.campus.market.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.market.dto.ReportCreateRequest;
import com.campus.market.entity.Goods;
import com.campus.market.entity.PlatformNotice;
import com.campus.market.entity.Report;
import com.campus.market.exception.BusinessException;
import com.campus.market.mapper.GoodsMapper;
import com.campus.market.mapper.PlatformNoticeMapper;
import com.campus.market.mapper.ReportMapper;
import com.campus.market.service.CommunityService;
import com.campus.market.vo.PublicNoticeVO;
import com.campus.market.vo.ReportSubmissionVO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CommunityServiceImpl implements CommunityService {
    private final ReportMapper reportMapper;
    private final GoodsMapper goodsMapper;
    private final PlatformNoticeMapper noticeMapper;

    @Override
    @Transactional
    public ReportSubmissionVO createGoodsReport(Long reporterId, ReportCreateRequest request) {
        // Serialize duplicate-report checks for the same goods inside this transaction.
        Goods goods = goodsMapper.selectByIdForUpdate(request.goodsId());
        if (goods == null) throw new BusinessException(HttpStatus.NOT_FOUND, "商品不存在");
        if (reporterId.equals(goods.getSellerId())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "不能举报自己发布的商品");
        }
        long pending = reportMapper.selectCount(Wrappers.<Report>lambdaQuery()
                .eq(Report::getReporterId, reporterId)
                .eq(Report::getGoodsId, goods.getId())
                .eq(Report::getStatus, "PENDING"));
        if (pending > 0) throw new BusinessException(HttpStatus.CONFLICT, "你已提交过该商品的待处理举报");

        Report report = new Report();
        report.setReporterId(reporterId);
        report.setReportedUserId(goods.getSellerId());
        report.setGoodsId(goods.getId());
        report.setReason(request.reason().trim());
        report.setDescription(request.description().trim());
        report.setStatus("PENDING");
        reportMapper.insert(report);
        Report saved = reportMapper.selectById(report.getId());
        return new ReportSubmissionVO(String.valueOf(saved.getId()), String.valueOf(saved.getGoodsId()),
                saved.getReason(), saved.getDescription(), saved.getStatus(), saved.getCreateTime());
    }

    @Override
    @Transactional(readOnly = true)
    public List<PublicNoticeVO> publishedNotices(int size) {
        return noticeMapper.selectList(Wrappers.<PlatformNotice>lambdaQuery()
                        .eq(PlatformNotice::getStatus, "PUBLISHED")
                        .orderByDesc(PlatformNotice::getPublishTime, PlatformNotice::getId)
                        .last("LIMIT " + size))
                .stream().map(item -> new PublicNoticeVO(String.valueOf(item.getId()), item.getTitle(),
                        item.getContent(), item.getPublishTime())).toList();
    }
}
