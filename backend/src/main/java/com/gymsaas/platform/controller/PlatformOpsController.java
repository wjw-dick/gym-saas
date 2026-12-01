package com.gymsaas.platform.controller;

import com.gymsaas.common.api.PageResult;
import com.gymsaas.common.api.R;
import com.gymsaas.common.audit.AuditLog;
import com.gymsaas.common.security.AuthContext;
import com.gymsaas.platform.entity.*;
import com.gymsaas.platform.service.PlatformOpsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/platform")
@RequiredArgsConstructor
public class PlatformOpsController {

    private final PlatformOpsService opsService;

    @GetMapping("/dashboard")
    public R<Map<String, Object>> dashboard() {
        return R.ok(opsService.dashboard());
    }

    // ---------- 套餐 ----------
    @GetMapping("/plans")
    public R<List<PlatformPlan>> plans() {
        return R.ok(opsService.plans());
    }

    @PostMapping("/plans")
    @AuditLog("新增套餐")
    public R<PlatformPlan> savePlan(@RequestBody PlatformPlan plan) {
        AuthContext.requireRole("PLATFORM_SUPER");
        return R.ok(opsService.savePlan(plan));
    }

    @PutMapping("/plans/{id}")
    @AuditLog("编辑套餐")
    public R<PlatformPlan> updatePlan(@PathVariable Long id, @RequestBody PlatformPlan plan) {
        AuthContext.requireRole("PLATFORM_SUPER");
        plan.setId(id);
        return R.ok(opsService.savePlan(plan));
    }

    @DeleteMapping("/plans/{id}")
    @AuditLog("删除套餐")
    public R<Void> deletePlan(@PathVariable Long id) {
        AuthContext.requireRole("PLATFORM_SUPER");
        opsService.deletePlan(id);
        return R.ok();
    }

    // ---------- 账单 ----------
    @GetMapping("/bills")
    public R<PageResult<PlatformBill>> bills(@RequestParam(defaultValue = "1") int page,
                                             @RequestParam(defaultValue = "20") int size,
                                             @RequestParam(required = false) String period,
                                             @RequestParam(required = false) String status) {
        return R.ok(opsService.bills(page, size, period, status));
    }

    @PostMapping("/bills/generate")
    @AuditLog("生成账单")
    public R<Map<String, Object>> generateBills(@RequestBody(required = false) Map<String, String> body) {
        AuthContext.requireRole("PLATFORM_SUPER", "PLATFORM_FINANCE");
        String period = body == null ? null : body.get("period");
        return R.ok(opsService.generateBills(period));
    }

    @PutMapping("/bills/{id}/paid")
    @AuditLog("标记账单已付")
    public R<Void> markPaid(@PathVariable Long id) {
        AuthContext.requireRole("PLATFORM_SUPER", "PLATFORM_FINANCE");
        opsService.markBillPaid(id);
        return R.ok();
    }

    // ---------- 公告 ----------
    @GetMapping("/announcements")
    public R<PageResult<PlatformAnnouncement>> announcements(@RequestParam(defaultValue = "1") int page,
                                                             @RequestParam(defaultValue = "20") int size,
                                                             @RequestParam(required = false) String status) {
        return R.ok(opsService.announcements(page, size, status));
    }

    @PostMapping("/announcements")
    @AuditLog("保存公告")
    public R<PlatformAnnouncement> saveAnnouncement(@RequestBody PlatformAnnouncement announcement) {
        AuthContext.requireRole("PLATFORM_SUPER", "PLATFORM_OPS");
        return R.ok(opsService.saveAnnouncement(announcement));
    }

    @PutMapping("/announcements/{id}/publish")
    @AuditLog("发布公告")
    public R<PlatformAnnouncement> publish(@PathVariable Long id) {
        AuthContext.requireRole("PLATFORM_SUPER", "PLATFORM_OPS");
        return R.ok(opsService.publishAnnouncement(id));
    }

    @GetMapping("/announcements/{id}/read-stats")
    public R<Map<String, Object>> readStats(@PathVariable Long id) {
        return R.ok(opsService.announcementReadStats(id));
    }

    // ---------- 平台账号 ----------
    @GetMapping("/accounts")
    public R<PageResult<PlatformAccount>> accounts(@RequestParam(defaultValue = "1") int page,
                                                   @RequestParam(defaultValue = "20") int size) {
        AuthContext.requireRole("PLATFORM_SUPER");
        return R.ok(opsService.accounts(page, size));
    }

    @PostMapping("/accounts")
    @AuditLog("新增平台账号")
    public R<PlatformAccount> createAccount(@RequestBody Map<String, String> body) {
        AuthContext.requireRole("PLATFORM_SUPER");
        return R.ok(opsService.createAccount(body.get("loginName"), body.get("password"),
                body.get("name"), body.getOrDefault("roleCode", "PLATFORM_OPS")));
    }

    @PutMapping("/accounts/{id}/status")
    @AuditLog("变更平台账号状态")
    public R<Void> toggleAccount(@PathVariable Long id, @RequestBody Map<String, String> body) {
        AuthContext.requireRole("PLATFORM_SUPER");
        opsService.toggleAccount(id, body.get("status"));
        return R.ok();
    }

    @PutMapping("/accounts/{id}/password")
    @AuditLog("重置平台账号密码")
    public R<Void> resetPassword(@PathVariable Long id, @RequestBody Map<String, String> body) {
        AuthContext.requireRole("PLATFORM_SUPER");
        opsService.resetPassword(id, body.get("password"));
        return R.ok();
    }

    // ---------- 审计 / 模板 ----------
    @GetMapping("/audits")
    public R<PageResult<PlatformAudit>> audits(@RequestParam(defaultValue = "1") int page,
                                               @RequestParam(defaultValue = "20") int size,
                                               @RequestParam(required = false) Long tenantId,
                                               @RequestParam(required = false) String action,
                                               @RequestParam(required = false) String operator) {
        return R.ok(opsService.audits(page, size, tenantId, action, operator));
    }

    @GetMapping("/templates")
    public R<List<PlatformInitTemplate>> templates() {
        return R.ok(opsService.templates());
    }

    @PutMapping("/templates/{id}")
    @AuditLog("更新初始化模板")
    public R<PlatformInitTemplate> saveTemplate(@PathVariable Long id, @RequestBody PlatformInitTemplate template) {
        AuthContext.requireRole("PLATFORM_SUPER");
        template.setId(id);
        return R.ok(opsService.saveTemplate(template));
    }
}
