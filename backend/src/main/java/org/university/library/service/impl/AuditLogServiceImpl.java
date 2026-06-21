package org.university.library.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.university.library.entity.AuditLog;
import org.university.library.mapper.AuditLogMapper;
import org.university.library.service.AuditLogService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

@Service
public class AuditLogServiceImpl extends ServiceImpl<AuditLogMapper, AuditLog> implements AuditLogService {
    @Override
    public Page<AuditLog> search(long pageNo, long pageSize, String operationType, Long operatorUserId,
                                 LocalDateTime startTime, LocalDateTime endTime) {
        LambdaQueryWrapper<AuditLog> wrapper = new LambdaQueryWrapper<AuditLog>()
                .eq(StringUtils.hasText(operationType), AuditLog::getOperationType, operationType)
                .eq(operatorUserId != null, AuditLog::getOperatorUserId, operatorUserId)
                .ge(startTime != null, AuditLog::getOperationTime, startTime)
                .le(endTime != null, AuditLog::getOperationTime, endTime)
                .orderByDesc(AuditLog::getOperationTime);
        return page(new Page<>(pageNo, pageSize), wrapper);
    }
}
