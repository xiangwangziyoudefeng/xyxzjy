package com.campus.market.service;

public interface AdminOperationLogService {
    void record(Long adminId, String module, String action, String targetType, String targetId, String detail);
}
