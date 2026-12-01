package com.gymsaas.tenant.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.gymsaas.common.api.BizException;
import com.gymsaas.common.api.ErrorCode;
import com.gymsaas.common.security.AuthPrincipal;
import com.gymsaas.common.security.JwtService;
import com.gymsaas.common.tenant.TenantContext;
import com.gymsaas.platform.entity.PlatformTenant;
import com.gymsaas.platform.mapper.PlatformTenantMapper;
import com.gymsaas.tenant.entity.TenantChannel;
import com.gymsaas.tenant.entity.TenantSupplier;
import com.gymsaas.tenant.mapper.TenantChannelMapper;
import com.gymsaas.tenant.mapper.TenantSupplierMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PartnerAuthService {

    private final PlatformTenantMapper tenantMapper;
    private final TenantSupplierMapper supplierMapper;
    private final TenantChannelMapper channelMapper;
    private final JwtService jwtService;

    public Map<String, Object> supplierLogin(String tenantCode, String phone, String code) {
        PlatformTenant tenant = requireTenant(tenantCode);
        TenantAuthService.checkTenantUsable(tenant);
        if (!"123456".equals(code)) {
            throw new BizException(ErrorCode.PARAM_ERROR, "验证码不正确（演示环境 123456）");
        }
        TenantSupplier supplier;
        try {
            TenantContext.set(tenant.getId());
            supplier = supplierMapper.selectOne(Wrappers.<TenantSupplier>lambdaQuery()
                    .eq(TenantSupplier::getPhone, phone).last("limit 1"));
        } finally {
            TenantContext.clear();
        }
        if (supplier == null) {
            throw new BizException(ErrorCode.LOGIN_FAILED, "供应商账号不存在");
        }
        if (!"ENABLED".equals(supplier.getStatus())) {
            throw new BizException(ErrorCode.ACCOUNT_DISABLED);
        }
        AuthPrincipal principal = new AuthPrincipal(supplier.getId(), "SUPPLIER", tenant.getId(),
                tenant.getTenantCode(), supplier.getName(), "SUPPLIER", null);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("token", jwtService.createToken(principal));
        result.put("expiresIn", jwtService.getExpireSeconds());
        result.put("user", Map.of("id", supplier.getId(), "name", supplier.getName(),
                "type", "SUPPLIER", "tenantCode", tenant.getTenantCode(), "tenantName", tenant.getTenantName()));
        return result;
    }

    public Map<String, Object> channelLogin(String tenantCode, String phone, String code) {
        PlatformTenant tenant = requireTenant(tenantCode);
        TenantAuthService.checkTenantUsable(tenant);
        if (!"123456".equals(code)) {
            throw new BizException(ErrorCode.PARAM_ERROR, "验证码不正确（演示环境 123456）");
        }
        TenantChannel channel;
        try {
            TenantContext.set(tenant.getId());
            channel = channelMapper.selectOne(Wrappers.<TenantChannel>lambdaQuery()
                    .eq(TenantChannel::getPhone, phone).last("limit 1"));
        } finally {
            TenantContext.clear();
        }
        if (channel == null) {
            throw new BizException(ErrorCode.LOGIN_FAILED, "渠道商账号不存在");
        }
        if (!"ENABLED".equals(channel.getStatus())) {
            throw new BizException(ErrorCode.ACCOUNT_DISABLED);
        }
        AuthPrincipal principal = new AuthPrincipal(channel.getId(), "CHANNEL", tenant.getId(),
                tenant.getTenantCode(), channel.getName(), "CHANNEL", channel.getStoreId());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("token", jwtService.createToken(principal));
        result.put("expiresIn", jwtService.getExpireSeconds());
        result.put("user", Map.of("id", channel.getId(), "name", channel.getName(),
                "type", "CHANNEL", "tenantCode", tenant.getTenantCode(), "tenantName", tenant.getTenantName()));
        return result;
    }

    private PlatformTenant requireTenant(String tenantCode) {
        PlatformTenant tenant = tenantMapper.selectOne(Wrappers.<PlatformTenant>lambdaQuery()
                .eq(PlatformTenant::getTenantCode, tenantCode));
        if (tenant == null) {
            throw new BizException(ErrorCode.TENANT_CODE_ERROR);
        }
        return tenant;
    }
}
