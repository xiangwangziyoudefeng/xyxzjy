package com.campus.market.service.impl;

import com.campus.market.entity.AdminOperationLog;
import com.campus.market.mapper.AdminOperationLogMapper;
import com.campus.market.service.AdminOperationLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Service
@RequiredArgsConstructor
public class AdminOperationLogServiceImpl implements AdminOperationLogService {
    private final AdminOperationLogMapper mapper;

    @Override
    public void record(Long adminId, String module, String action, String targetType, String targetId, String detail) {
        if (adminId == null) return;
        AdminOperationLog log = new AdminOperationLog();
        log.setAdminId(adminId);
        log.setModule(module);
        log.setAction(action);
        log.setTargetType(targetType);
        log.setTargetId(targetId);
        log.setDetail(detail == null ? null : detail.substring(0, Math.min(detail.length(), 500)));
        log.setIpAddress(currentIp());
        log.setResult("SUCCESS");
        mapper.insert(log);
    }

    private String currentIp() {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)) {
            return null;
        }
        var request = attributes.getRequest();
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) return forwarded.split(",")[0].trim();
        return request.getRemoteAddr();
    }
}
