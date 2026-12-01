package com.gymsaas.tenant.controller;

import com.gymsaas.common.api.PageResult;
import com.gymsaas.common.api.R;
import com.gymsaas.common.audit.AuditLog;
import com.gymsaas.tenant.entity.*;
import com.gymsaas.tenant.service.CmsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/tenant")
@RequiredArgsConstructor
public class TenantCmsController {

    private final CmsService cmsService;

    public record LeadStatusReq(String status, Long assigneeId, String assigneeName) {
    }

    @GetMapping("/cms/categories")
    public R<List<TenantArticleCategory>> categories() {
        return R.ok(cmsService.categories());
    }

    @PostMapping("/cms/categories")
    @AuditLog("保存 CMS 栏目")
    public R<TenantArticleCategory> saveCategory(@RequestBody TenantArticleCategory category) {
        return R.ok(cmsService.saveCategory(category));
    }

    @GetMapping("/cms/articles")
    public R<PageResult<TenantArticle>> articles(@RequestParam(defaultValue = "1") int page,
                                                 @RequestParam(defaultValue = "20") int size,
                                                 @RequestParam(required = false) String status,
                                                 @RequestParam(required = false) String keyword) {
        return R.ok(cmsService.articles(page, size, status, keyword));
    }

    @PostMapping("/cms/articles")
    @AuditLog("保存文章")
    public R<TenantArticle> saveArticle(@RequestBody TenantArticle article) {
        return R.ok(cmsService.saveArticle(article));
    }

    @PostMapping("/cms/articles/{id}/publish")
    @AuditLog("发布文章")
    public R<TenantArticle> publish(@PathVariable Long id) {
        return R.ok(cmsService.publishArticle(id));
    }

    @DeleteMapping("/cms/articles/{id}")
    @AuditLog("删除文章")
    public R<Void> deleteArticle(@PathVariable Long id) {
        cmsService.deleteArticle(id);
        return R.ok();
    }

    @GetMapping("/cms/banners")
    public R<List<TenantBanner>> banners() {
        return R.ok(cmsService.banners());
    }

    @PostMapping("/cms/banners")
    @AuditLog("保存 Banner")
    public R<TenantBanner> saveBanner(@RequestBody TenantBanner banner) {
        return R.ok(cmsService.saveBanner(banner));
    }

    @DeleteMapping("/cms/banners/{id}")
    @AuditLog("删除 Banner")
    public R<Void> deleteBanner(@PathVariable Long id) {
        cmsService.deleteBanner(id);
        return R.ok();
    }

    @GetMapping("/cms/leads")
    public R<PageResult<TenantLead>> leads(@RequestParam(defaultValue = "1") int page,
                                           @RequestParam(defaultValue = "20") int size,
                                           @RequestParam(required = false) String status) {
        return R.ok(cmsService.leads(page, size, status));
    }

    @PostMapping("/cms/leads")
    @AuditLog("录入留资线索")
    public R<TenantLead> saveLead(@RequestBody TenantLead lead) {
        return R.ok(cmsService.saveLead(lead));
    }

    @PutMapping("/cms/leads/{id}")
    @AuditLog("分配跟进线索")
    public R<TenantLead> updateLead(@PathVariable Long id, @RequestBody LeadStatusReq req) {
        return R.ok(cmsService.updateLead(id, req.status(), req.assigneeId(), req.assigneeName()));
    }
}
