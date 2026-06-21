package org.university.library.aop;

import org.university.library.entity.AuditLog;
import org.university.library.mapper.AuditLogMapper;
import org.university.library.utils.HttpUtil;
import org.university.library.utils.SecurityUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Aspect
@Component
@RequiredArgsConstructor
public class OperationLogAspect {
    private final AuditLogMapper auditLogMapper;
    private final HttpServletRequest request;
    private final ObjectMapper objectMapper;

    @AfterReturning("@annotation(operationLog)")
    public void afterReturning(JoinPoint joinPoint, OperationLog operationLog) {
        AuditLog log = new AuditLog();
        log.setOperatorUserId(SecurityUtil.currentUserId());
        log.setOperationType(operationLog.type());
        log.setOperationTime(java.time.LocalDateTime.now());
        log.setIpAddress(HttpUtil.clientIp(request));
        log.setOperationSummary(limitSummary(operationLog.summary()
                + "，路径：" + request.getMethod() + " " + request.getRequestURI()
                + requestArgs(joinPoint)));
        auditLogMapper.insert(log);
    }

    private String requestArgs(JoinPoint joinPoint) {
        String args = Arrays.stream(joinPoint.getArgs())
                .filter(arg -> arg != null && !(arg instanceof ServletRequest) && !(arg instanceof ServletResponse))
                .map(this::toSafeText)
                .filter(text -> !text.isBlank())
                .reduce((left, right) -> left + "; " + right)
                .orElse("");
        return args.isBlank() ? "" : "，参数：" + args;
    }

    private String toSafeText(Object arg) {
        try {
            return maskSensitive(objectMapper.writeValueAsString(arg));
        } catch (Exception e) {
            return maskSensitive(String.valueOf(arg));
        }
    }

    private String maskSensitive(String text) {
        return text
                .replaceAll("(?i)(password|oldPassword|newPassword|captchaCode|captchaKey)(\"?\\s*[:=]\\s*\"?)[^\",)}]+", "$1$2***")
                .replaceAll("(?i)(idCardNo|id_card_no)(\"?\\s*[:=]\\s*\"?)[^\",)}]+", "$1$2***")
                .replaceAll("(?i)(phone)(\"?\\s*[:=]\\s*\"?)[^\",)}]+", "$1$2***");
    }

    private String limitSummary(String summary) {
        return summary.length() <= 500 ? summary : summary.substring(0, 497) + "...";
    }
}
