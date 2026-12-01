package com.gymsaas.site.controller;

import com.gymsaas.common.api.BizException;
import com.gymsaas.common.api.ErrorCode;
import com.gymsaas.common.api.PageResult;
import com.gymsaas.common.api.R;
import com.gymsaas.common.tenant.TenantContext;
import com.gymsaas.platform.entity.PlatformTenant;
import com.gymsaas.platform.mapper.PlatformTenantMapper;
import com.gymsaas.tenant.entity.TenantLead;
import com.gymsaas.tenant.service.CmsService;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/site")
@RequiredArgsConstructor
public class SiteController {

    private final PlatformTenantMapper platformTenantMapper;
    private final CmsService cmsService;

    public record LeadReq(String name, String phone, String remark, String source, Long storeId) {
    }

    @GetMapping("/{tenantCode}/home")
    public R<Map<String, Object>> home(@PathVariable String tenantCode) {
        return R.ok(cmsService.publicSite(tenantCode));
    }

    @GetMapping("/{tenantCode}/articles")
    public R<PageResult<Map<String, Object>>> articles(@PathVariable String tenantCode,
                                                       @RequestParam(defaultValue = "1") int page,
                                                       @RequestParam(defaultValue = "10") int size,
                                                       @RequestParam(required = false) Long categoryId) {
        return R.ok(cmsService.publicArticles(tenantCode, page, size, categoryId));
    }

    @GetMapping("/{tenantCode}/articles/{id}")
    public R<Map<String, Object>> article(@PathVariable String tenantCode, @PathVariable Long id) {
        return R.ok(cmsService.publicArticle(tenantCode, id));
    }

    @GetMapping("/{tenantCode}/stores/{id}")
    public R<Map<String, Object>> store(@PathVariable String tenantCode, @PathVariable Long id) {
        return R.ok(cmsService.publicStore(tenantCode, id));
    }

    @PostMapping("/{tenantCode}/leads")
    public R<Void> submitLead(@PathVariable String tenantCode, @RequestBody LeadReq req) {
        PlatformTenant tenant = platformTenantMapper.selectOne(Wrappers.<PlatformTenant>lambdaQuery()
                .eq(PlatformTenant::getTenantCode, tenantCode));
        if (tenant == null) {
            throw new BizException(ErrorCode.TENANT_CODE_ERROR);
        }
        TenantContext.set(tenant.getId());
        try {
            TenantLead lead = new TenantLead();
            lead.setStoreId(req.storeId());
            lead.setName(req.name());
            lead.setPhone(req.phone());
            lead.setRemark(req.remark());
            lead.setSource(req.source() == null ? "WEBSITE" : req.source());
            cmsService.saveLead(lead);
        } finally {
            TenantContext.clear();
        }
        return R.ok();
    }
}
