package com.gymsaas.common.audit;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gymsaas.common.security.AuthContext;
import com.gymsaas.common.security.AuthPrincipal;
import com.gymsaas.common.util.IpUtil;
import com.gymsaas.platform.entity.PlatformAudit;
import com.gymsaas.platform.mapper.PlatformAuditMapper;
import com.gymsaas.tenant.entity.TenantAudit;
import com.gymsaas.tenant.mapper.TenantAuditMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class AuditAspect {

    private final PlatformAuditMapper platformAuditMapper;
    private final TenantAuditMapper tenantAuditMapper;
    private final ObjectMapper objectMapper;

    @Around("@annotation(auditLog)")
    public Object around(ProceedingJoinPoint joinPoint, AuditLog auditLog) throws Throwable {
        Object result = joinPoint.proceed();
        try {
            writeLog(joinPoint, auditLog);
        } catch (Exception e) {
            log.warn("写入审计日志失败", e);
        }
        return result;
    }

    private void writeLog(ProceedingJoinPoint joinPoint, AuditLog auditLog) {
        AuthPrincipal principal = AuthContext.get();
        if (principal == null) {
            return;
        }
        String target = joinPoint.getSignature().getDeclaringType().getSimpleName()
                + "#" + joinPoint.getSignature().getName();
        String detail = "{}";
        try {
            detail = objectMapper.writeValueAsString(joinPoint.getArgs())
                    .replaceAll("(\"password\"\\s*:\\s*\")[^\"]*", "$1***");
            if (detail.length() > 2000) {
                detail = detail.substring(0, 2000);
            }
        } catch (Exception ignored) {
        }
        String ip = null;
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            HttpServletRequest request = attrs.getRequest();
            ip = IpUtil.getIp(request);
        }
        if (principal.isPlatform()) {
            PlatformAudit audit = new PlatformAudit();
            audit.setTenantId(principal.tenantId());
            audit.setOperatorType("PLATFORM");
            audit.setOperatorId(principal.id());
            audit.setOperatorName(principal.name());
            audit.setAction(auditLog.value());
            audit.setTarget(target);
            audit.setIp(ip);
            audit.setDetail(detail);
            platformAuditMapper.insert(audit);
        } else if (principal.isTenant()) {
            TenantAudit audit = new TenantAudit();
            audit.setTenantId(principal.tenantId());
            audit.setStoreId(principal.storeId());
            audit.setAccountId(principal.id());
            audit.setAccountName(principal.name());
            audit.setAction(auditLog.value());
            audit.setTarget(target);
            audit.setIp(ip);
            audit.setDetail(detail);
            tenantAuditMapper.insert(audit);
        }
    }
}
