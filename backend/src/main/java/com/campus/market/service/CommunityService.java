package com.campus.market.service;

import com.campus.market.dto.ReportCreateRequest;
import com.campus.market.vo.PublicNoticeVO;
import com.campus.market.vo.ReportSubmissionVO;

import java.util.List;

public interface CommunityService {
    ReportSubmissionVO createGoodsReport(Long reporterId, ReportCreateRequest request);

    List<PublicNoticeVO> publishedNotices(int size);
}
