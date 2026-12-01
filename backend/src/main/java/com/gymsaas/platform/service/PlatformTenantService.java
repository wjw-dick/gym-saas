package com.gymsaas.platform.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gymsaas.common.api.BizException;
import com.gymsaas.common.api.ErrorCode;
import com.gymsaas.common.api.PageResult;
import com.gymsaas.common.tenant.TenantContext;
import com.gymsaas.platform.entity.PlatformPlan;
import com.gymsaas.platform.entity.PlatformTenant;
import com.gymsaas.platform.mapper.PlatformPlanMapper;
import com.gymsaas.platform.mapper.PlatformTenantMapper;
import com.gymsaas.tenant.entity.*;
import com.gymsaas.tenant.mapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PlatformTenantService {

    private final PlatformTenantMapper tenantMapper;
    private final PlatformPlanMapper planMapper;
    private final TenantAccountMapper accountMapper;
    private final TenantStoreMapper storeMapper;
    private final TenantRoleMapper roleMapper;
    private final TenantMenuMapper menuMapper;
    private final TenantParamMapper paramMapper;
    private final PasswordEncoder passwordEncoder;
    private final com.gymsaas.common.tenant.TenantGuardService tenantGuardService;

    public PageResult<PlatformTenant> page(int page, int size, String keyword, String status) {
        LambdaQueryWrapper<PlatformTenant> wrapper = Wrappers.<PlatformTenant>lambdaQuery()
                .and(keyword != null && !keyword.isBlank(), w -> w
                        .like(PlatformTenant::getTenantCode, keyword)
                        .or().like(PlatformTenant::getTenantName, keyword))
                .eq(status != null && !status.isBlank(), PlatformTenant::getStatus, status)
                .orderByDesc(PlatformTenant::getId);
        return PageResult.of(tenantMapper.selectPage(new Page<>(page, size), wrapper));
    }

    public PlatformTenant get(Long id) {
        PlatformTenant tenant = tenantMapper.selectById(id);
        if (tenant == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "租户不存在");
        }
        return tenant;
    }

    @Transactional
    public PlatformTenant provision(Map<String, Object> body) {
        String tenantCode = String.valueOf(body.get("tenantCode"));
        String tenantName = String.valueOf(body.get("tenantName"));
        Long planId = Long.valueOf(String.valueOf(body.getOrDefault("planId", 2)));
        if (tenantCode == null || tenantCode.isBlank() || tenantName == null || tenantName.isBlank()) {
            throw new BizException(ErrorCode.PARAM_ERROR, "租户编码与名称为必填项");
        }
        Long exists = tenantMapper.selectCount(
                Wrappers.<PlatformTenant>lambdaQuery().eq(PlatformTenant::getTenantCode, tenantCode));
        if (exists > 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "租户编码已存在");
        }
        PlatformPlan plan = planMapper.selectById(planId);
        if (plan == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "套餐不存在");
        }
        PlatformTenant tenant = new PlatformTenant();
        tenant.setTenantCode(tenantCode);
        tenant.setTenantName(tenantName);
        tenant.setIndustry(String.valueOf(body.getOrDefault("industry", "健身")));
        tenant.setContact(String.valueOf(body.getOrDefault("contact", "")));
        tenant.setPhone(String.valueOf(body.getOrDefault("phone", "")));
        tenant.setPlanId(plan.getId());
        tenant.setStatus("TRIAL");
        tenant.setExpireAt(LocalDateTime.now().plusDays(14));
        tenant.setSeatQuota(plan.getSeatNum());
        tenant.setStoreQuota(plan.getStoreNum());
        tenant.setStorageQuota(plan.getStorageGb());
        tenant.setSmsQuota(plan.getSmsNum());
        tenant.setApiQuota(plan.getApiNum());
        tenant.setStorageUsed(java.math.BigDecimal.ZERO);
        tenant.setSmsUsed(0);
        tenant.setApiUsed(0L);
        tenantMapper.insert(tenant);

        try {
            TenantContext.set(tenant.getId());
            initTenant(tenant, plan, body);
        } finally {
            TenantContext.clear();
        }
        return tenant;
    }

    private void initTenant(PlatformTenant tenant, PlatformPlan plan, Map<String, Object> body) {
        String storeName = String.valueOf(body.getOrDefault("storeName", tenant.getTenantName() + "·总店"));
        TenantStore store = new TenantStore();
        store.setTenantId(tenant.getId());
        store.setParentId(0L);
        store.setName(storeName);
        store.setCode("HQ");
        store.setBusinessHours("06:00-23:00");
        store.setStatus("ENABLED");
        store.setSort(1);
        storeMapper.insert(store);

        String loginName = String.valueOf(body.getOrDefault("adminLoginName", "admin"));
        String password = String.valueOf(body.getOrDefault("adminPassword", "Admin@123"));
        TenantAccount account = new TenantAccount();
        account.setTenantId(tenant.getId());
        account.setLoginName(loginName);
        account.setPassword(passwordEncoder.encode(password));
        account.setName(String.valueOf(body.getOrDefault("adminName", "租户管理员")));
        account.setPhone(String.valueOf(body.getOrDefault("phone", "")));
        account.setRoleCode("ADMIN");
        account.setStatus("ENABLED");
        accountMapper.insert(account);

        String[][] roles = {
                {"租户管理员", "ADMIN", "ALL", "*"},
                {"店长", "MANAGER", "STORE", "dashboard,member,card,course,booking,venue,order,store,staff,equipment,marketing,report"},
                {"前台/会籍", "STAFF", "STORE", "dashboard,member,card,booking,order"},
                {"财务", "FINANCE", "ALL", "dashboard,order,report"},
                {"教练", "COACH", "SELF", "dashboard,booking,equipment"}
        };
        for (String[] r : roles) {
            TenantRole role = new TenantRole();
            role.setTenantId(tenant.getId());
            role.setName(r[0]);
            role.setCode(r[1]);
            role.setDataScope(r[2]);
            role.setPermissions(r[3]);
            role.setStatus("ENABLED");
            roleMapper.insert(role);
        }

        String[][] menus = {
                {"工作台", "/dashboard", "dashboard"}, {"会员管理", "/member", "member"},
                {"卡与权益", "/card", "card"}, {"课程排课", "/course", "course"},
                {"约课签到", "/booking", "booking"}, {"场地预约", "/venue", "venue"},
                {"订单退款", "/order", "order"}, {"门店管理", "/store", "store"},
                {"教练员工", "/staff", "staff"}, {"门店设备", "/equipment", "equipment"},
                {"营销卡券", "/marketing", "marketing"}, {"供应商", "/supplier", "supplier"},
                {"渠道商", "/channel", "channel"}, {"CMS 官网", "/cms", "cms"},
                {"公众号运营", "/wechat", "wechat"},
                {"统计报表", "/report", "report"}, {"系统配置", "/system", "system"}
        };
        for (int i = 0; i < menus.length; i++) {
            TenantMenu menu = new TenantMenu();
            menu.setTenantId(tenant.getId());
            menu.setClient("PC");
            menu.setParentId(0L);
            menu.setName(menus[i][0]);
            menu.setPath(menus[i][1]);
            menu.setComponent(menus[i][2]);
            menu.setSort(i + 1);
            menu.setRoleCodes("ADMIN,MANAGER,STAFF,FINANCE,COACH");
            menu.setStatus("ENABLED");
            menuMapper.insert(menu);
        }

        String[][] params = {
                {"siteName", tenant.getTenantName(), "站点名称"},
                {"cancelHours", "2", "开课前可取消小时数"},
                {"noShowLimit", "3", "爽约次数阈值"},
                {"refundThreshold", "500", "退款自动审批阈值"},
                {"bookingRule", "权益匹配优先,到期最近优先,余额最小优先", "自动选卡规则"},
                {"waitConfirmMinutes", "15", "候补补位确认时限"}
        };
        for (String[] p : params) {
            TenantParam param = new TenantParam();
            param.setTenantId(tenant.getId());
            param.setParamKey(p[0]);
            param.setParamValue(p[1]);
            param.setRemark(p[2]);
            paramMapper.insert(param);
        }
    }

    @Transactional
    public PlatformTenant updateStatus(Long id, String status) {
        PlatformTenant tenant = get(id);
        List<String> allowed = List.of("TRIAL", "NORMAL", "CREDIT_HOLD", "DISABLED", "ARCHIVED");
        if (!allowed.contains(status)) {
            throw new BizException(ErrorCode.PARAM_ERROR, "不支持的租户状态");
        }
        tenant.setStatus(status);
        if ("NORMAL".equals(status) && tenant.getExpireAt() != null
                && tenant.getExpireAt().isBefore(LocalDateTime.now())) {
            tenant.setExpireAt(LocalDateTime.now().plusYears(1));
        }
        tenantMapper.updateById(tenant);
        tenantGuardService.evict(id);
        return tenant;
    }

    @Transactional
    public PlatformTenant renew(Long id, int months) {
        PlatformTenant tenant = get(id);
        LocalDateTime base = tenant.getExpireAt() == null || tenant.getExpireAt().isBefore(LocalDateTime.now())
                ? LocalDateTime.now() : tenant.getExpireAt();
        tenant.setExpireAt(base.plusMonths(months));
        tenant.setStatus("NORMAL");
        tenantMapper.updateById(tenant);
        tenantGuardService.evict(id);
        return tenant;
    }

    @Transactional
    public PlatformTenant update(Long id, PlatformTenant body) {
        PlatformTenant tenant = get(id);
        if (body.getTenantName() != null) {
            tenant.setTenantName(body.getTenantName());
        }
        if (body.getContact() != null) {
            tenant.setContact(body.getContact());
        }
        if (body.getPhone() != null) {
            tenant.setPhone(body.getPhone());
        }
        if (body.getPlanId() != null) {
            PlatformPlan plan = planMapper.selectById(body.getPlanId());
            if (plan == null) {
                throw new BizException(ErrorCode.NOT_FOUND, "套餐不存在");
            }
            tenant.setPlanId(plan.getId());
            tenant.setSeatQuota(plan.getSeatNum());
            tenant.setStoreQuota(plan.getStoreNum());
            tenant.setStorageQuota(plan.getStorageGb());
            tenant.setSmsQuota(plan.getSmsNum());
            tenant.setApiQuota(plan.getApiNum());
        }
        if (body.getSeatQuota() != null) tenant.setSeatQuota(body.getSeatQuota());
        if (body.getStoreQuota() != null) tenant.setStoreQuota(body.getStoreQuota());
        if (body.getStorageQuota() != null) tenant.setStorageQuota(body.getStorageQuota());
        if (body.getSmsQuota() != null) tenant.setSmsQuota(body.getSmsQuota());
        if (body.getApiQuota() != null) tenant.setApiQuota(body.getApiQuota());
        tenantMapper.updateById(tenant);
        tenantGuardService.evict(id);
        return tenant;
    }

    @Transactional
    public void delete(Long id) {
        PlatformTenant tenant = get(id);
        tenant.setStatus("ARCHIVED");
        tenantMapper.updateById(tenant);
        tenantMapper.deleteById(id);
        tenantGuardService.evict(id);
    }

    public void checkSeatQuota(Long tenantId) {
        PlatformTenant tenant = get(tenantId);
        Long seats = accountMapper.selectCount(Wrappers.<TenantAccount>lambdaQuery());
        if (seats >= tenant.getSeatQuota()) {
            throw new BizException(ErrorCode.QUOTA_EXCEEDED, "账号席位已达上限（" + tenant.getSeatQuota() + "），请升级套餐");
        }
    }

    public void checkStoreQuota(Long tenantId) {
        PlatformTenant tenant = get(tenantId);
        Long stores = storeMapper.selectCount(Wrappers.<TenantStore>lambdaQuery());
        if (stores >= tenant.getStoreQuota()) {
            throw new BizException(ErrorCode.QUOTA_EXCEEDED, "门店数已达上限（" + tenant.getStoreQuota() + "），请升级套餐");
        }
    }
}
