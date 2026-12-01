package com.gymsaas.tenant.controller;

import com.gymsaas.common.api.PageResult;
import com.gymsaas.common.api.R;
import com.gymsaas.common.audit.AuditLog;
import com.gymsaas.common.security.AuthContext;
import com.gymsaas.tenant.entity.*;
import com.gymsaas.tenant.service.TenantSystemService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/tenant")
@RequiredArgsConstructor
public class TenantSystemController {

    private final TenantSystemService systemService;

    public record AccountReq(TenantAccount account, String password) {
    }

    public record StatusReq(String status) {
    }

    public record OpenAppReq(String name, String ipWhitelist) {
    }

    @GetMapping("/me")
    public R<Map<String, Object>> me() {
        return R.ok(Map.of("id", AuthContext.accountId(), "name", AuthContext.require().name(),
                "role", AuthContext.role(), "storeId", AuthContext.get().storeId()));
    }

    // ---------------- 门店 ----------------
    @GetMapping("/stores")
    public R<List<TenantStore>> stores() {
        return R.ok(systemService.stores());
    }

    @PostMapping("/stores")
    @AuditLog("新增门店")
    public R<TenantStore> createStore(@RequestBody TenantStore store) {
        AuthContext.requireRole("ADMIN", "MANAGER");
        return R.ok(systemService.saveStore(store));
    }

    @PutMapping("/stores/{id}")
    @AuditLog("编辑门店")
    public R<TenantStore> updateStore(@PathVariable Long id, @RequestBody TenantStore store) {
        AuthContext.requireRole("ADMIN", "MANAGER");
        store.setId(id);
        return R.ok(systemService.saveStore(store));
    }

    @DeleteMapping("/stores/{id}")
    @AuditLog("删除门店")
    public R<Void> deleteStore(@PathVariable Long id) {
        AuthContext.requireRole("ADMIN");
        systemService.deleteStore(id);
        return R.ok();
    }

    // ---------------- 员工 ----------------
    @GetMapping("/accounts")
    public R<PageResult<TenantAccount>> accounts(@RequestParam(defaultValue = "1") int page,
                                                 @RequestParam(defaultValue = "20") int size,
                                                 @RequestParam(required = false) String keyword,
                                                 @RequestParam(required = false) Long storeId) {
        return R.ok(systemService.accounts(page, size, keyword, storeId));
    }

    @PostMapping("/accounts")
    @AuditLog("新增员工账号")
    public R<TenantAccount> createAccount(@RequestBody AccountReq req) {
        AuthContext.requireRole("ADMIN");
        return R.ok(systemService.saveAccount(req.account(), req.password()));
    }

    @PutMapping("/accounts/{id}")
    @AuditLog("编辑员工账号")
    public R<TenantAccount> updateAccount(@PathVariable Long id, @RequestBody AccountReq req) {
        AuthContext.requireRole("ADMIN");
        req.account().setId(id);
        return R.ok(systemService.saveAccount(req.account(), req.password()));
    }

    @PutMapping("/accounts/{id}/status")
    @AuditLog("变更员工账号状态")
    public R<Void> toggleAccount(@PathVariable Long id, @RequestBody StatusReq req) {
        AuthContext.requireRole("ADMIN");
        systemService.toggleAccount(id, req.status());
        return R.ok();
    }

    // ---------------- 角色 / 参数 / 菜单 ----------------
    @GetMapping("/roles")
    public R<List<TenantRole>> roles() {
        return R.ok(systemService.roles());
    }

    @PostMapping("/roles")
    @AuditLog("保存角色")
    public R<TenantRole> saveRole(@RequestBody TenantRole role) {
        AuthContext.requireRole("ADMIN");
        return R.ok(systemService.saveRole(role));
    }

    @GetMapping("/params")
    public R<List<TenantParam>> params() {
        return R.ok(systemService.params());
    }

    @PutMapping("/params")
    @AuditLog("修改全局参数")
    public R<Void> saveParams(@RequestBody Map<String, String> params) {
        AuthContext.requireRole("ADMIN");
        systemService.saveParams(params);
        return R.ok();
    }

    @GetMapping("/menus")
    public R<List<TenantMenu>> menus() {
        return R.ok(systemService.menus());
    }

    @GetMapping("/audits")
    public R<PageResult<TenantAudit>> audits(@RequestParam(defaultValue = "1") int page,
                                             @RequestParam(defaultValue = "20") int size,
                                             @RequestParam(required = false) String action,
                                             @RequestParam(required = false) Long storeId) {
        return R.ok(systemService.audits(page, size, action, storeId));
    }

    // ---------------- 公众号 / 开放应用 ----------------
    @GetMapping("/wechat-accounts")
    public R<List<Map<String, Object>>> wechatAccounts() {
        return R.ok(systemService.wechatAccounts());
    }

    @PostMapping("/wechat-accounts")
    @AuditLog("保存公众号凭证")
    public R<Void> saveWechat(@RequestBody TenantWechatAccount account) {
        AuthContext.requireRole("ADMIN");
        systemService.saveWechatAccount(account);
        return R.ok();
    }

    @GetMapping("/open-apps")
    public R<List<Map<String, Object>>> openApps() {
        return R.ok(systemService.openApps());
    }

    @PostMapping("/open-apps")
    @AuditLog("创建开放应用")
    public R<Map<String, Object>> createOpenApp(@RequestBody OpenAppReq req) {
        AuthContext.requireRole("ADMIN");
        return R.ok(systemService.createOpenApp(req.name(), req.ipWhitelist()));
    }

    @GetMapping("/dashboard")
    public R<Map<String, Object>> dashboard() {
        return R.ok(systemService.dashboard());
    }

    @GetMapping("/todos/summary")
    public R<Map<String, Object>> todos() {
        return R.ok(systemService.todoSummary());
    }
}
