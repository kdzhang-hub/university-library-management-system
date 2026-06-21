package org.university.library.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import org.university.library.entity.AuditLog;

import java.time.LocalDateTime;

public interface AuditLogService extends IService<AuditLog> {
    Page<AuditLog> search(long pageNo, long pageSize, String operationType, Long operatorUserId,
                          LocalDateTime startTime, LocalDateTime endTime);
}
