package com.gymsaas.tenant.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.gymsaas.common.api.BizException;
import com.gymsaas.common.api.ErrorCode;
import com.gymsaas.common.security.AuthPrincipal;
import com.gymsaas.common.security.JwtService;
import com.gymsaas.common.tenant.TenantContext;
import com.gymsaas.platform.entity.PlatformTenant;
import com.gymsaas.platform.mapper.PlatformTenantMapper;
import com.gymsaas.tenant.entity.TenantAccount;
import com.gymsaas.tenant.mapper.TenantAccountMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class TenantAuthService {

    private final PlatformTenantMapper tenantMapper;
    private final TenantAccountMapper accountMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public Map<String, Object> login(String tenantCode, String loginName, String password) {
        PlatformTenant tenant = tenantMapper.selectOne(
                Wrappers.<PlatformTenant>lambdaQuery().eq(PlatformTenant::getTenantCode, tenantCode));
        if (tenant == null) {
            throw new BizException(ErrorCode.TENANT_CODE_ERROR);
        }
        checkTenantUsable(tenant);
        TenantAccount account;
        try {
            TenantContext.set(tenant.getId());
            account = accountMapper.selectOne(
                    Wrappers.<TenantAccount>lambdaQuery().eq(TenantAccount::getLoginName, loginName));
            if (account == null || !passwordEncoder.matches(password, account.getPassword())) {
                throw new BizException(ErrorCode.LOGIN_FAILED);
            }
            if (!"ENABLED".equals(account.getStatus())) {
                throw new BizException(ErrorCode.ACCOUNT_DISABLED);
            }
            account.setLastLoginAt(LocalDateTime.now());
            accountMapper.updateById(account);
        } finally {
            TenantContext.clear();
        }

        AuthPrincipal principal = new AuthPrincipal(account.getId(), "TENANT", tenant.getId(),
                tenant.getTenantCode(), account.getName(), account.getRoleCode(), account.getStoreId());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("token", jwtService.createToken(principal));
        result.put("expiresIn", jwtService.getExpireSeconds());
        result.put("user", Map.of("id", account.getId(), "name", account.getName(),
                "role", account.getRoleCode(), "type", "TENANT", "tenantId", tenant.getId(),
                "tenantCode", tenant.getTenantCode(), "tenantName", tenant.getTenantName(),
                "storeId", account.getStoreId() == null ? 0 : account.getStoreId()));
        return result;
    }

    public static void checkTenantUsable(PlatformTenant tenant) {
        if ("DISABLED".equals(tenant.getStatus())) {
            throw new BizException(ErrorCode.TENANT_DISABLED);
        }
        if ("ARCHIVED".equals(tenant.getStatus())) {
            throw new BizException(ErrorCode.TENANT_EXPIRED);
        }
        if (tenant.getExpireAt() != null && tenant.getExpireAt().isBefore(LocalDateTime.now())) {
            throw new BizException(ErrorCode.TENANT_EXPIRED);
        }
    }
}
