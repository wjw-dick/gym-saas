package com.gymsaas.tenant.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gymsaas.common.api.BizException;
import com.gymsaas.common.api.ErrorCode;
import com.gymsaas.common.api.PageResult;
import com.gymsaas.common.security.AuthContext;
import com.gymsaas.common.tenant.TenantContext;
import com.gymsaas.common.util.CryptoUtil;
import com.gymsaas.platform.entity.PlatformTenant;
import com.gymsaas.platform.mapper.PlatformTenantMapper;
import com.gymsaas.tenant.entity.*;
import com.gymsaas.tenant.mapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TenantSystemService {

    private final TenantStoreMapper storeMapper;
    private final TenantAccountMapper accountMapper;
    private final TenantRoleMapper roleMapper;
    private final TenantParamMapper paramMapper;
    private final TenantMenuMapper menuMapper;
    private final TenantAuditMapper auditMapper;
    private final TenantWechatAccountMapper wechatAccountMapper;
    private final TenantOpenAppMapper openAppMapper;
    private final TenantMemberMapper memberMapper;
    private final TenantBookingMapper bookingMapper;
    private final TenantOrderMapper orderMapper;
    private final TenantRefundMapper refundMapper;
    private final TenantInspectionTaskMapper inspectionTaskMapper;
    private final TenantRepairOrderMapper repairOrderMapper;
    private final TenantScheduleMapper scheduleMapper;
    private final PlatformTenantMapper platformTenantMapper;
    private final PasswordEncoder passwordEncoder;
    private final CryptoUtil cryptoUtil;

    // ---------------- 门店 ----------------
    public List<TenantStore> stores() {
        Long scope = AuthContext.scopedStoreId();
        return storeMapper.selectList(Wrappers.<TenantStore>lambdaQuery()
                .eq(scope != null, TenantStore::getId, scope)
                .orderByAsc(TenantStore::getSort));
    }

    @Transactional
    public TenantStore saveStore(TenantStore store) {
        Long tenantId = TenantContext.require();
        if (store.getId() == null) {
            PlatformTenant tenant = platformTenantMapper.selectById(tenantId);
            Long count = storeMapper.selectCount(Wrappers.lambdaQuery());
            if (tenant != null && count >= tenant.getStoreQuota()) {
                throw new BizException(ErrorCode.QUOTA_EXCEEDED,
                        "门店数已达套餐上限（" + tenant.getStoreQuota() + "），请升级套餐");
            }
            store.setTenantId(tenantId);
            store.setParentId(store.getParentId() == null ? 0L : store.getParentId());
            store.setStatus(store.getStatus() == null ? "ENABLED" : store.getStatus());
            store.setSort(store.getSort() == null ? 0 : store.getSort());
            storeMapper.insert(store);
        } else {
            storeMapper.updateById(store);
        }
        return store;
    }

    public void deleteStore(Long id) {
        Long used = accountMapper.selectCount(Wrappers.<TenantAccount>lambdaQuery().eq(TenantAccount::getStoreId, id));
        if (used > 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "门店下仍有员工，不能删除");
        }
        storeMapper.deleteById(id);
    }

    // ---------------- 员工账号 ----------------
    public PageResult<TenantAccount> accounts(int page, int size, String keyword, Long storeId) {
        LambdaQueryWrapper<TenantAccount> wrapper = Wrappers.<TenantAccount>lambdaQuery()
                .and(keyword != null && !keyword.isBlank(), w -> w.like(TenantAccount::getName, keyword)
                        .or().like(TenantAccount::getLoginName, keyword))
                .eq(storeId != null, TenantAccount::getStoreId, storeId)
                .orderByDesc(TenantAccount::getId);
        return PageResult.of(accountMapper.selectPage(new Page<>(page, size), wrapper));
    }

    @Transactional
    public TenantAccount saveAccount(TenantAccount account, String password) {
        Long tenantId = TenantContext.require();
        if (account.getId() == null) {
            PlatformTenant tenant = platformTenantMapper.selectById(tenantId);
            Long count = accountMapper.selectCount(Wrappers.lambdaQuery());
            if (tenant != null && count >= tenant.getSeatQuota()) {
                throw new BizException(ErrorCode.QUOTA_EXCEEDED,
                        "账号席位已达套餐上限（" + tenant.getSeatQuota() + "），请升级套餐");
            }
            Long exists = accountMapper.selectCount(Wrappers.<TenantAccount>lambdaQuery()
                    .eq(TenantAccount::getLoginName, account.getLoginName()));
            if (exists > 0) {
                throw new BizException(ErrorCode.PARAM_ERROR, "登录名已存在");
            }
            account.setTenantId(tenantId);
            account.setPassword(passwordEncoder.encode(password == null || password.isBlank() ? "123456" : password));
            account.setStatus(account.getStatus() == null ? "ENABLED" : account.getStatus());
            accountMapper.insert(account);
        } else {
            if (password != null && !password.isBlank()) {
                account.setPassword(passwordEncoder.encode(password));
            }
            accountMapper.updateById(account);
        }
        return account;
    }

    public void toggleAccount(Long id, String status) {
        TenantAccount account = accountMapper.selectById(id);
        if (account == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "账号不存在");
        }
        account.setStatus(status);
        accountMapper.updateById(account);
    }

    // ---------------- 角色 / 参数 / 菜单 ----------------
    public List<TenantRole> roles() {
        return roleMapper.selectList(Wrappers.<TenantRole>lambdaQuery().orderByAsc(TenantRole::getId));
    }

    public TenantRole saveRole(TenantRole role) {
        if (role.getId() == null) {
            role.setTenantId(TenantContext.require());
            role.setStatus("ENABLED");
            roleMapper.insert(role);
        } else {
            roleMapper.updateById(role);
        }
        return role;
    }

    public List<TenantParam> params() {
        return paramMapper.selectList(Wrappers.<TenantParam>lambdaQuery().orderByAsc(TenantParam::getId));
    }

    @Transactional
    public void saveParams(Map<String, String> params) {
        for (Map.Entry<String, String> entry : params.entrySet()) {
            TenantParam param = paramMapper.selectOne(Wrappers.<TenantParam>lambdaQuery()
                    .eq(TenantParam::getParamKey, entry.getKey()));
            if (param == null) {
                param = new TenantParam();
                param.setTenantId(TenantContext.require());
                param.setParamKey(entry.getKey());
                param.setParamValue(entry.getValue());
                paramMapper.insert(param);
            } else {
                param.setParamValue(entry.getValue());
                paramMapper.updateById(param);
            }
        }
    }

    public String param(String key, String defaultValue) {
        TenantParam param = paramMapper.selectOne(Wrappers.<TenantParam>lambdaQuery()
                .eq(TenantParam::getParamKey, key));
        return param == null || param.getParamValue() == null ? defaultValue : param.getParamValue();
    }

    public List<TenantMenu> menus() {
        return menuMapper.selectList(Wrappers.<TenantMenu>lambdaQuery()
                .eq(TenantMenu::getClient, "PC").orderByAsc(TenantMenu::getSort));
    }

    public PageResult<TenantAudit> audits(int page, int size, String action, Long storeId) {
        return PageResult.of(auditMapper.selectPage(new Page<>(page, size),
                Wrappers.<TenantAudit>lambdaQuery()
                        .like(action != null && !action.isBlank(), TenantAudit::getAction, action)
                        .eq(storeId != null, TenantAudit::getStoreId, storeId)
                        .orderByDesc(TenantAudit::getId)));
    }

    // ---------------- 公众号凭证 ----------------
    public List<Map<String, Object>> wechatAccounts() {
        return wechatAccountMapper.selectList(Wrappers.<TenantWechatAccount>lambdaQuery()
                .orderByAsc(TenantWechatAccount::getId)).stream().map(a -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", a.getId());
            map.put("appType", a.getAppType());
            map.put("appName", a.getAppName());
            map.put("appId", a.getAppId());
            map.put("serverUrl", a.getServerUrl());
            map.put("status", a.getStatus());
            map.put("secretConfigured", a.getAppSecret() != null && !a.getAppSecret().isBlank());
            map.put("createdAt", a.getCreatedAt());
            return map;
        }).collect(Collectors.toList());
    }

    @Transactional
    public void saveWechatAccount(TenantWechatAccount account) {
        TenantWechatAccount exists = account.getId() == null ? null : wechatAccountMapper.selectById(account.getId());
        if (exists == null) {
            account.setTenantId(TenantContext.require());
            if (account.getAppSecret() != null) {
                account.setAppSecret(cryptoUtil.encrypt(account.getAppSecret()));
            }
            if (account.getToken() != null) {
                account.setToken(cryptoUtil.encrypt(account.getToken()));
            }
            if (account.getAesKey() != null) {
                account.setAesKey(cryptoUtil.encrypt(account.getAesKey()));
            }
            if (account.getStatus() == null) {
                account.setStatus("ENABLED");
            }
            wechatAccountMapper.insert(account);
        } else {
            exists.setAppName(account.getAppName());
            exists.setAppId(account.getAppId());
            exists.setServerUrl(account.getServerUrl());
            exists.setStatus(account.getStatus());
            if (account.getAppSecret() != null && !account.getAppSecret().isBlank()) {
                exists.setAppSecret(cryptoUtil.encrypt(account.getAppSecret()));
            }
            if (account.getToken() != null && !account.getToken().isBlank()) {
                exists.setToken(cryptoUtil.encrypt(account.getToken()));
            }
            if (account.getAesKey() != null && !account.getAesKey().isBlank()) {
                exists.setAesKey(cryptoUtil.encrypt(account.getAesKey()));
            }
            wechatAccountMapper.updateById(exists);
        }
    }

    // ---------------- 开放应用 ----------------
    public List<Map<String, Object>> openApps() {
        return openAppMapper.selectList(Wrappers.<TenantOpenApp>lambdaQuery()
                .orderByDesc(TenantOpenApp::getId)).stream().map(a -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", a.getId());
            map.put("appKey", a.getAppKey());
            map.put("name", a.getName());
            map.put("ipWhitelist", a.getIpWhitelist());
            map.put("status", a.getStatus());
            map.put("createdAt", a.getCreatedAt());
            return map;
        }).collect(Collectors.toList());
    }

    @Transactional
    public Map<String, Object> createOpenApp(String name, String ipWhitelist) {
        String appKey = "ak_" + UUID.randomUUID().toString().replace("-", "").substring(0, 20);
        String appSecret = "sk_" + UUID.randomUUID().toString().replace("-", "");
        TenantOpenApp app = new TenantOpenApp();
        app.setTenantId(TenantContext.require());
        app.setAppKey(appKey);
        app.setAppSecret(cryptoUtil.encrypt(appSecret));
        app.setName(name);
        app.setIpWhitelist(ipWhitelist);
        app.setStatus("ENABLED");
        openAppMapper.insert(app);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("appKey", appKey);
        result.put("appSecret", appSecret);
        result.put("id", app.getId());
        return result;
    }

    // ---------------- 工作台 ----------------
    public Map<String, Object> dashboard() {
        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
        Long newMembers = memberMapper.selectCount(Wrappers.<TenantMember>lambdaQuery()
                .ge(TenantMember::getCreatedAt, startOfDay));
        Long todayBookings = bookingMapper.selectCount(Wrappers.<TenantBooking>lambdaQuery()
                .ge(TenantBooking::getCreatedAt, startOfDay));
        Long todayCheckins = bookingMapper.selectCount(Wrappers.<TenantBooking>lambdaQuery()
                .ge(TenantBooking::getCheckedInAt, startOfDay));
        List<TenantOrder> todayOrders = orderMapper.selectList(Wrappers.<TenantOrder>lambdaQuery()
                .eq(TenantOrder::getStatus, "PAID").ge(TenantOrder::getPaidAt, startOfDay));
        BigDecimal todayRevenue = todayOrders.stream().map(TenantOrder::getPayAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        Long pendingRefunds = refundMapper.selectCount(Wrappers.<TenantRefund>lambdaQuery()
                .eq(TenantRefund::getStatus, "PENDING"));
        Long pendingRepairs = repairOrderMapper.selectCount(Wrappers.<TenantRepairOrder>lambdaQuery()
                .ne(TenantRepairOrder::getStatus, "DONE").ne(TenantRepairOrder::getStatus, "ACCEPTED"));
        Long overdueInspections = inspectionTaskMapper.selectCount(Wrappers.<TenantInspectionTask>lambdaQuery()
                .eq(TenantInspectionTask::getStatus, "PENDING").lt(TenantInspectionTask::getDueDate, LocalDate.now()));
        Long todaySchedules = scheduleMapper.selectCount(Wrappers.<TenantSchedule>lambdaQuery()
                .eq(TenantSchedule::getStatus, "PUBLISHED")
                .ge(TenantSchedule::getStartTime, startOfDay)
                .lt(TenantSchedule::getStartTime, startOfDay.plusDays(1)));

        List<Map<String, Object>> trend = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate date = LocalDate.now().minusDays(i);
            LocalDateTime dayStart = date.atStartOfDay();
            LocalDateTime dayEnd = dayStart.plusDays(1);
            List<TenantOrder> orders = orderMapper.selectList(Wrappers.<TenantOrder>lambdaQuery()
                    .eq(TenantOrder::getStatus, "PAID")
                    .ge(TenantOrder::getPaidAt, dayStart).lt(TenantOrder::getPaidAt, dayEnd));
            BigDecimal revenue = orders.stream().map(TenantOrder::getPayAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            Long bookings = bookingMapper.selectCount(Wrappers.<TenantBooking>lambdaQuery()
                    .ge(TenantBooking::getCreatedAt, dayStart).lt(TenantBooking::getCreatedAt, dayEnd));
            Map<String, Object> day = new LinkedHashMap<>();
            day.put("date", date.toString().substring(5));
            day.put("revenue", revenue);
            day.put("bookings", bookings);
            trend.add(day);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("newMembers", newMembers);
        result.put("todayBookings", todayBookings);
        result.put("todayCheckins", todayCheckins);
        result.put("todayRevenue", todayRevenue);
        result.put("pendingRefunds", pendingRefunds);
        result.put("pendingRepairs", pendingRepairs);
        result.put("overdueInspections", overdueInspections);
        result.put("todaySchedules", todaySchedules);
        result.put("trend", trend);
        return result;
    }

    public Map<String, Object> todoSummary() {
        Long pendingRefunds = refundMapper.selectCount(Wrappers.<TenantRefund>lambdaQuery()
                .eq(TenantRefund::getStatus, "PENDING"));
        Long pendingRepairs = repairOrderMapper.selectCount(Wrappers.<TenantRepairOrder>lambdaQuery()
                .ne(TenantRepairOrder::getStatus, "DONE").ne(TenantRepairOrder::getStatus, "ACCEPTED"));
        Long pendingInspections = inspectionTaskMapper.selectCount(Wrappers.<TenantInspectionTask>lambdaQuery()
                .eq(TenantInspectionTask::getStatus, "PENDING"));
        Long overdueInspections = inspectionTaskMapper.selectCount(Wrappers.<TenantInspectionTask>lambdaQuery()
                .eq(TenantInspectionTask::getStatus, "PENDING").lt(TenantInspectionTask::getDueDate, LocalDate.now()));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("pendingRefunds", pendingRefunds);
        result.put("pendingRepairs", pendingRepairs);
        result.put("pendingInspections", pendingInspections);
        result.put("overdueInspections", overdueInspections);
        return result;
    }
}
