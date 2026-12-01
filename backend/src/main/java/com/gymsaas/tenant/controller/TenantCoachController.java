package com.gymsaas.tenant.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.gymsaas.common.api.R;
import com.gymsaas.common.audit.AuditLog;
import com.gymsaas.common.security.AuthContext;
import com.gymsaas.common.tenant.TenantContext;
import com.gymsaas.tenant.entity.TenantCoach;
import com.gymsaas.tenant.mapper.TenantCoachMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/tenant/coaches")
@RequiredArgsConstructor
public class TenantCoachController {

    private final TenantCoachMapper coachMapper;

    @GetMapping
    public R<List<TenantCoach>> list(@RequestParam(required = false) Long storeId) {
        Long scope = AuthContext.scopedStoreId();
        Long finalStore = scope != null ? scope : storeId;
        return R.ok(coachMapper.selectList(Wrappers.<TenantCoach>lambdaQuery()
                .eq(finalStore != null, TenantCoach::getStoreId, finalStore)
                .orderByDesc(TenantCoach::getId)));
    }

    @PostMapping
    @AuditLog("新增教练")
    public R<TenantCoach> create(@RequestBody TenantCoach coach) {
        coach.setTenantId(TenantContext.require());
        coach.setStatus(coach.getStatus() == null ? "ENABLED" : coach.getStatus());
        if (coach.getRating() == null) {
            coach.setRating(new java.math.BigDecimal("5.00"));
        }
        coachMapper.insert(coach);
        return R.ok(coach);
    }

    @PutMapping("/{id}")
    @AuditLog("编辑教练")
    public R<TenantCoach> update(@PathVariable Long id, @RequestBody TenantCoach coach) {
        coach.setId(id);
        coachMapper.updateById(coach);
        return R.ok(coach);
    }
}
