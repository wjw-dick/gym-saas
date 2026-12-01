package com.gymsaas.platform.controller;

import com.gymsaas.common.api.PageResult;
import com.gymsaas.common.api.R;
import com.gymsaas.common.audit.AuditLog;
import com.gymsaas.common.security.AuthContext;
import com.gymsaas.platform.entity.PlatformTenant;
import com.gymsaas.platform.service.PlatformTenantService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/platform/tenants")
@RequiredArgsConstructor
public class PlatformTenantController {

    private final PlatformTenantService tenantService;

    @GetMapping
    public R<PageResult<PlatformTenant>> page(@RequestParam(defaultValue = "1") int page,
                                              @RequestParam(defaultValue = "20") int size,
                                              @RequestParam(required = false) String keyword,
                                              @RequestParam(required = false) String status) {
        return R.ok(tenantService.page(page, size, keyword, status));
    }

    @GetMapping("/{id}")
    public R<PlatformTenant> get(@PathVariable Long id) {
        return R.ok(tenantService.get(id));
    }

    @PostMapping
    @AuditLog("开通租户")
    public R<PlatformTenant> provision(@RequestBody Map<String, Object> body) {
        AuthContext.requireRole("PLATFORM_SUPER", "PLATFORM_OPS");
        return R.ok(tenantService.provision(body));
    }

    @PutMapping("/{id}")
    @AuditLog("编辑租户")
    public R<PlatformTenant> update(@PathVariable Long id, @RequestBody PlatformTenant body) {
        AuthContext.requireRole("PLATFORM_SUPER", "PLATFORM_OPS");
        return R.ok(tenantService.update(id, body));
    }

    @PutMapping("/{id}/status")
    @AuditLog("变更租户状态")
    public R<PlatformTenant> updateStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        AuthContext.requireRole("PLATFORM_SUPER", "PLATFORM_OPS");
        return R.ok(tenantService.updateStatus(id, body.get("status")));
    }

    @PutMapping("/{id}/renew")
    @AuditLog("租户续期")
    public R<PlatformTenant> renew(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        AuthContext.requireRole("PLATFORM_SUPER", "PLATFORM_OPS");
        int months = Integer.parseInt(String.valueOf(body.getOrDefault("months", 12)));
        return R.ok(tenantService.renew(id, months));
    }

    @DeleteMapping("/{id}")
    @AuditLog("归档租户")
    public R<Void> delete(@PathVariable Long id) {
        AuthContext.requireRole("PLATFORM_SUPER");
        tenantService.delete(id);
        return R.ok();
    }
}
