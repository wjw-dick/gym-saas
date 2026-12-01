package com.gymsaas.payment.controller;

import com.gymsaas.common.api.R;
import com.gymsaas.common.audit.AuditLog;
import com.gymsaas.common.security.AuthContext;
import com.gymsaas.payment.entity.PlatformPayConfig;
import com.gymsaas.payment.entity.TenantPayConfig;
import com.gymsaas.payment.service.PayConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class PayConfigController {

    private final PayConfigService payConfigService;

    @GetMapping("/platform/pay-configs")
    public R<List<Map<String, Object>>> platformConfigs() {
        AuthContext.requireRole("PLATFORM_SUPER", "PLATFORM_FINANCE");
        return R.ok(payConfigService.platformConfigs());
    }

    @PostMapping("/platform/pay-configs")
    @AuditLog("保存平台支付配置")
    public R<Void> savePlatform(@RequestBody PlatformPayConfig config) {
        AuthContext.requireRole("PLATFORM_SUPER");
        payConfigService.savePlatform(config);
        return R.ok();
    }

    @GetMapping("/tenant/pay-configs")
    public R<List<Map<String, Object>>> tenantConfigs() {
        AuthContext.requireRole("ADMIN");
        return R.ok(payConfigService.tenantConfigs());
    }

    @PostMapping("/tenant/pay-configs")
    @AuditLog("保存租户支付配置")
    public R<Void> saveTenant(@RequestBody TenantPayConfig config) {
        AuthContext.requireRole("ADMIN");
        payConfigService.saveTenant(config);
        return R.ok();
    }
}
