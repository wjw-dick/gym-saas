package com.gymsaas.platform.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gymsaas.common.api.BizException;
import com.gymsaas.common.api.ErrorCode;
import com.gymsaas.common.api.PageResult;
import com.gymsaas.common.tenant.TenantContext;
import com.gymsaas.platform.entity.*;
import com.gymsaas.platform.mapper.*;
import com.gymsaas.tenant.mapper.TenantAccountMapper;
import com.gymsaas.tenant.mapper.TenantStoreMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PlatformOpsService {

    private final PlatformPlanMapper planMapper;
    private final PlatformTenantMapper tenantMapper;
    private final PlatformBillMapper billMapper;
    private final PlatformAnnouncementMapper announcementMapper;
    private final PlatformAnnouncementReadMapper announcementReadMapper;
    private final PlatformAccountMapper accountMapper;
    private final PlatformAuditMapper auditMapper;
    private final PlatformInitTemplateMapper templateMapper;
    private final TenantAccountMapper tenantAccountMapper;
    private final TenantStoreMapper tenantStoreMapper;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper;
    private final com.gymsaas.common.tenant.TenantGuardService tenantGuardService;

    // ---------------- 套餐 ----------------
    public List<PlatformPlan> plans() {
        return planMapper.selectList(Wrappers.<PlatformPlan>lambdaQuery().orderByAsc(PlatformPlan::getPrice));
    }

    public PlatformPlan savePlan(PlatformPlan plan) {
        if (plan.getId() == null) {
            planMapper.insert(plan);
        } else {
            planMapper.updateById(plan);
        }
        return plan;
    }

    public void deletePlan(Long id) {
        Long used = tenantMapper.selectCount(Wrappers.<PlatformTenant>lambdaQuery().eq(PlatformTenant::getPlanId, id));
        if (used > 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "该套餐已被租户使用，不能删除");
        }
        planMapper.deleteById(id);
    }

    // ---------------- 账单 ----------------
    public PageResult<PlatformBill> bills(int page, int size, String period, String status) {
        return PageResult.of(billMapper.selectPage(new Page<>(page, size),
                Wrappers.<PlatformBill>lambdaQuery()
                        .eq(period != null && !period.isBlank(), PlatformBill::getPeriod, period)
                        .eq(status != null && !status.isBlank(), PlatformBill::getStatus, status)
                        .orderByDesc(PlatformBill::getId)));
    }

    @Transactional
    public Map<String, Object> generateBills(String period) {
        String targetPeriod = period == null || period.isBlank() ? YearMonth.now().toString() : period;
        List<PlatformTenant> tenants = tenantMapper.selectList(
                Wrappers.<PlatformTenant>lambdaQuery().in(PlatformTenant::getStatus, "TRIAL", "NORMAL", "CREDIT_HOLD"));
        int created = 0;
        for (PlatformTenant tenant : tenants) {
            Long exists = billMapper.selectCount(Wrappers.<PlatformBill>lambdaQuery()
                    .eq(PlatformBill::getTenantId, tenant.getId()).eq(PlatformBill::getPeriod, targetPeriod));
            if (exists > 0) {
                continue;
            }
            PlatformPlan plan = planMapper.selectById(tenant.getPlanId());
            if (plan == null) {
                continue;
            }
            int seats = 0;
            int stores = 0;
            try {
                TenantContext.set(tenant.getId());
                seats = Math.toIntExact(tenantAccountMapper.selectCount(Wrappers.lambdaQuery()));
                stores = Math.toIntExact(tenantStoreMapper.selectCount(Wrappers.lambdaQuery()));
            } finally {
                TenantContext.clear();
            }
            BigDecimal seatFee = plan.getSeatPrice().multiply(BigDecimal.valueOf(Math.max(0, seats - plan.getSeatNum())));
            BigDecimal storageFee = plan.getStoragePrice().multiply(BigDecimal.valueOf(plan.getStorageGb()));
            BigDecimal smsFee = plan.getSmsPrice().multiply(BigDecimal.valueOf(tenant.getSmsUsed()));
            BigDecimal apiFee = plan.getApiPrice().multiply(BigDecimal.valueOf(tenant.getApiUsed()));
            BigDecimal amount = plan.getPrice().add(seatFee).add(storageFee).add(smsFee).add(apiFee)
                    .setScale(2, RoundingMode.HALF_UP);
            List<Map<String, Object>> items = new ArrayList<>();
            items.add(item("套餐基础费-" + plan.getPlanName(), plan.getPrice()));
            items.add(item("超额席位费(" + Math.max(0, seats - plan.getSeatNum()) + " 席)", seatFee));
            items.add(item("存储费(" + plan.getStorageGb() + "GB)", storageFee));
            items.add(item("短信费(" + tenant.getSmsUsed() + " 条)", smsFee));
            items.add(item("API 调用费(" + tenant.getApiUsed() + " 次)", apiFee));

            PlatformBill bill = new PlatformBill();
            bill.setBillNo("B" + targetPeriod.replace("-", "") + String.format("%04d", tenant.getId()));
            bill.setTenantId(tenant.getId());
            bill.setPeriod(targetPeriod);
            bill.setAmount(amount);
            bill.setStatus("UNPAID");
            try {
                bill.setItemsJson(objectMapper.writeValueAsString(items));
            } catch (Exception e) {
                bill.setItemsJson("[]");
            }
            billMapper.insert(bill);
            created++;
        }
        return Map.of("period", targetPeriod, "created", created);
    }

    private Map<String, Object> item(String name, BigDecimal amount) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("name", name);
        item.put("amount", amount.setScale(2, RoundingMode.HALF_UP));
        return item;
    }

    public void markBillPaid(Long id) {
        PlatformBill bill = billMapper.selectById(id);
        if (bill == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "账单不存在");
        }
        bill.setStatus("PAID");
        bill.setPaidAt(LocalDateTime.now());
        billMapper.updateById(bill);
        PlatformTenant tenant = tenantMapper.selectById(bill.getTenantId());
        if (tenant != null && "CREDIT_HOLD".equals(tenant.getStatus())) {
            tenant.setStatus("NORMAL");
            tenantMapper.updateById(tenant);
            tenantGuardService.evict(tenant.getId());
        }
    }

    // ---------------- 公告 ----------------
    public PageResult<PlatformAnnouncement> announcements(int page, int size, String status) {
        return PageResult.of(announcementMapper.selectPage(new Page<>(page, size),
                Wrappers.<PlatformAnnouncement>lambdaQuery()
                        .eq(status != null && !status.isBlank(), PlatformAnnouncement::getStatus, status)
                        .orderByDesc(PlatformAnnouncement::getId)));
    }

    public PlatformAnnouncement saveAnnouncement(PlatformAnnouncement announcement) {
        if (announcement.getId() == null) {
            announcementMapper.insert(announcement);
        } else {
            announcementMapper.updateById(announcement);
        }
        return announcement;
    }

    public PlatformAnnouncement publishAnnouncement(Long id) {
        PlatformAnnouncement announcement = announcementMapper.selectById(id);
        if (announcement == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "公告不存在");
        }
        announcement.setStatus("PUBLISHED");
        announcement.setPublishedAt(LocalDateTime.now());
        announcementMapper.updateById(announcement);
        return announcement;
    }

    public Map<String, Object> announcementReadStats(Long id) {
        Long readCount = announcementReadMapper.selectCount(
                Wrappers.<PlatformAnnouncementRead>lambdaQuery().eq(PlatformAnnouncementRead::getAnnouncementId, id));
        Long tenantCount = tenantMapper.selectCount(Wrappers.<PlatformTenant>lambdaQuery()
                .in(PlatformTenant::getStatus, "TRIAL", "NORMAL", "CREDIT_HOLD"));
        return Map.of("readCount", readCount, "tenantCount", tenantCount);
    }

    // ---------------- 平台账号 ----------------
    public PageResult<PlatformAccount> accounts(int page, int size) {
        return PageResult.of(accountMapper.selectPage(new Page<>(page, size),
                Wrappers.<PlatformAccount>lambdaQuery().orderByDesc(PlatformAccount::getId)));
    }

    public PlatformAccount createAccount(String loginName, String password, String name, String roleCode) {
        Long exists = accountMapper.selectCount(
                Wrappers.<PlatformAccount>lambdaQuery().eq(PlatformAccount::getLoginName, loginName));
        if (exists > 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "登录名已存在");
        }
        PlatformAccount account = new PlatformAccount();
        account.setLoginName(loginName);
        account.setPassword(passwordEncoder.encode(password));
        account.setName(name);
        account.setRoleCode(roleCode);
        account.setStatus("ENABLED");
        accountMapper.insert(account);
        return account;
    }

    public void toggleAccount(Long id, String status) {
        PlatformAccount account = accountMapper.selectById(id);
        if (account == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "账号不存在");
        }
        account.setStatus(status);
        accountMapper.updateById(account);
    }

    public void resetPassword(Long id, String password) {
        PlatformAccount account = accountMapper.selectById(id);
        if (account == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "账号不存在");
        }
        account.setPassword(passwordEncoder.encode(password));
        accountMapper.updateById(account);
    }

    // ---------------- 审计 / 模板 / 看板 ----------------
    public PageResult<PlatformAudit> audits(int page, int size, Long tenantId, String action, String operator) {
        return PageResult.of(auditMapper.selectPage(new Page<>(page, size),
                Wrappers.<PlatformAudit>lambdaQuery()
                        .eq(tenantId != null, PlatformAudit::getTenantId, tenantId)
                        .like(action != null && !action.isBlank(), PlatformAudit::getAction, action)
                        .like(operator != null && !operator.isBlank(), PlatformAudit::getOperatorName, operator)
                        .orderByDesc(PlatformAudit::getId)));
    }

    public List<PlatformInitTemplate> templates() {
        return templateMapper.selectList(Wrappers.<PlatformInitTemplate>lambdaQuery());
    }

    public PlatformInitTemplate saveTemplate(PlatformInitTemplate template) {
        if (template.getId() == null) {
            templateMapper.insert(template);
        } else {
            templateMapper.updateById(template);
        }
        return template;
    }

    public Map<String, Object> dashboard() {
        long tenantTotal = tenantMapper.selectCount(Wrappers.lambdaQuery());
        long trial = tenantMapper.selectCount(Wrappers.<PlatformTenant>lambdaQuery().eq(PlatformTenant::getStatus, "TRIAL"));
        long normal = tenantMapper.selectCount(Wrappers.<PlatformTenant>lambdaQuery().eq(PlatformTenant::getStatus, "NORMAL"));
        long expiring = tenantMapper.selectCount(Wrappers.<PlatformTenant>lambdaQuery()
                .le(PlatformTenant::getExpireAt, LocalDateTime.now().plusDays(30))
                .ge(PlatformTenant::getExpireAt, LocalDateTime.now()));
        List<PlatformBill> unpaid = billMapper.selectList(
                Wrappers.<PlatformBill>lambdaQuery().eq(PlatformBill::getStatus, "UNPAID"));
        BigDecimal unpaidAmount = unpaid.stream().map(PlatformBill::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        List<PlatformTenant> tenants = tenantMapper.selectList(Wrappers.lambdaQuery());
        BigDecimal storageUsed = tenants.stream().map(t -> t.getStorageUsed() == null ? BigDecimal.ZERO : t.getStorageUsed())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long smsUsed = tenants.stream().mapToLong(t -> t.getSmsUsed() == null ? 0 : t.getSmsUsed()).sum();
        long apiUsed = tenants.stream().mapToLong(t -> t.getApiUsed() == null ? 0 : t.getApiUsed()).sum();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("tenantTotal", tenantTotal);
        result.put("trial", trial);
        result.put("normal", normal);
        result.put("expiring", expiring);
        result.put("unpaidAmount", unpaidAmount);
        result.put("storageUsed", storageUsed);
        result.put("smsUsed", smsUsed);
        result.put("apiUsed", apiUsed);
        result.put("monthBills", billMapper.selectCount(Wrappers.<PlatformBill>lambdaQuery()
                .eq(PlatformBill::getPeriod, YearMonth.now().toString())));
        return result;
    }

    public Map<String, Object> tenantOptions() {
        List<PlatformTenant> list = tenantMapper.selectList(Wrappers.<PlatformTenant>lambdaQuery()
                .select(PlatformTenant::getId, PlatformTenant::getTenantCode, PlatformTenant::getTenantName));
        return Map.of("list", list);
    }

    public BigDecimal monthRevenue() {
        List<PlatformBill> bills = billMapper.selectList(Wrappers.<PlatformBill>lambdaQuery()
                .eq(PlatformBill::getStatus, "PAID")
                .likeRight(PlatformBill::getPeriod, YearMonth.now().toString()));
        return bills.stream().map(PlatformBill::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
