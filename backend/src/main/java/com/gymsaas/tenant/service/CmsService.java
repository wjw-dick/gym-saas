package com.gymsaas.tenant.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gymsaas.common.api.BizException;
import com.gymsaas.common.api.ErrorCode;
import com.gymsaas.common.api.PageResult;
import com.gymsaas.common.tenant.TenantContext;
import com.gymsaas.platform.entity.PlatformTenant;
import com.gymsaas.platform.mapper.PlatformTenantMapper;
import com.gymsaas.tenant.entity.*;
import com.gymsaas.tenant.mapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CmsService {

    private final TenantArticleCategoryMapper categoryMapper;
    private final TenantArticleMapper articleMapper;
    private final TenantBannerMapper bannerMapper;
    private final TenantLeadMapper leadMapper;
    private final TenantStoreMapper storeMapper;
    private final TenantCourseMapper courseMapper;
    private final TenantCoachMapper coachMapper;
    private final TenantCardTypeMapper cardTypeMapper;
    private final PlatformTenantMapper platformTenantMapper;

    public List<TenantArticleCategory> categories() {
        return categoryMapper.selectList(Wrappers.<TenantArticleCategory>lambdaQuery()
                .orderByAsc(TenantArticleCategory::getSort));
    }

    public TenantArticleCategory saveCategory(TenantArticleCategory category) {
        if (category.getId() == null) {
            category.setTenantId(TenantContext.require());
            category.setStatus("ENABLED");
            categoryMapper.insert(category);
        } else {
            categoryMapper.updateById(category);
        }
        return category;
    }

    public PageResult<TenantArticle> articles(int page, int size, String status, String keyword) {
        return PageResult.of(articleMapper.selectPage(new Page<>(page, size),
                Wrappers.<TenantArticle>lambdaQuery()
                        .eq(status != null && !status.isBlank(), TenantArticle::getStatus, status)
                        .like(keyword != null && !keyword.isBlank(), TenantArticle::getTitle, keyword)
                        .orderByDesc(TenantArticle::getId)));
    }

    public TenantArticle saveArticle(TenantArticle article) {
        if (article.getId() == null) {
            article.setTenantId(TenantContext.require());
            article.setStatus(article.getStatus() == null ? "DRAFT" : article.getStatus());
            articleMapper.insert(article);
        } else {
            articleMapper.updateById(article);
        }
        return article;
    }

    public void deleteArticle(Long id) {
        articleMapper.deleteById(id);
    }

    public TenantArticle publishArticle(Long id) {
        TenantArticle article = articleMapper.selectById(id);
        if (article == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "文章不存在");
        }
        article.setStatus("PUBLISHED");
        article.setPublishedAt(LocalDateTime.now());
        articleMapper.updateById(article);
        return article;
    }

    public List<TenantBanner> banners() {
        return bannerMapper.selectList(Wrappers.<TenantBanner>lambdaQuery()
                .eq(TenantBanner::getStatus, "ENABLED").orderByAsc(TenantBanner::getSort));
    }

    public TenantBanner saveBanner(TenantBanner banner) {
        if (banner.getId() == null) {
            banner.setTenantId(TenantContext.require());
            banner.setStatus("ENABLED");
            bannerMapper.insert(banner);
        } else {
            bannerMapper.updateById(banner);
        }
        return banner;
    }

    public void deleteBanner(Long id) {
        bannerMapper.deleteById(id);
    }

    public PageResult<TenantLead> leads(int page, int size, String status) {
        return PageResult.of(leadMapper.selectPage(new Page<>(page, size),
                Wrappers.<TenantLead>lambdaQuery()
                        .eq(status != null && !status.isBlank(), TenantLead::getStatus, status)
                        .orderByDesc(TenantLead::getId)));
    }

    public TenantLead saveLead(TenantLead lead) {
        lead.setTenantId(TenantContext.require());
        lead.setStatus("NEW");
        leadMapper.insert(lead);
        return lead;
    }

    public TenantLead updateLead(Long id, String status, Long assigneeId, String assigneeName) {
        TenantLead lead = leadMapper.selectById(id);
        if (lead == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "线索不存在");
        }
        lead.setStatus(status);
        lead.setAssigneeId(assigneeId);
        lead.setAssigneeName(assigneeName);
        leadMapper.updateById(lead);
        return lead;
    }

    public Map<String, Object> publicSite(String tenantCode) {
        PlatformTenant tenant = platformTenantMapper.selectOne(Wrappers.<PlatformTenant>lambdaQuery()
                .eq(PlatformTenant::getTenantCode, tenantCode));
        if (tenant == null) {
            throw new BizException(ErrorCode.TENANT_CODE_ERROR);
        }
        TenantContext.set(tenant.getId());
        try {
            List<TenantStore> stores = storeMapper.selectList(Wrappers.<TenantStore>lambdaQuery()
                    .eq(TenantStore::getStatus, "ENABLED").orderByAsc(TenantStore::getSort));
            List<TenantArticle> articles = articleMapper.selectList(Wrappers.<TenantArticle>lambdaQuery()
                    .eq(TenantArticle::getStatus, "PUBLISHED").orderByDesc(TenantArticle::getPublishedAt).last("limit 6"));
            List<TenantCourse> courses = courseMapper.selectList(Wrappers.<TenantCourse>lambdaQuery()
                    .eq(TenantCourse::getStatus, "ENABLED"));
            List<TenantCoach> coaches = coachMapper.selectList(Wrappers.<TenantCoach>lambdaQuery()
                    .eq(TenantCoach::getStatus, "ENABLED"));
            List<TenantCardType> cardTypes = cardTypeMapper.selectList(Wrappers.<TenantCardType>lambdaQuery()
                    .eq(TenantCardType::getStatus, "ENABLED").orderByAsc(TenantCardType::getSort));
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("tenantName", tenant.getTenantName());
            result.put("tenantCode", tenant.getTenantCode());
            result.put("stores", stores);
            result.put("banners", banners());
            result.put("articles", articles);
            result.put("courses", courses);
            result.put("coaches", coaches);
            result.put("cardTypes", cardTypes);
            result.put("articleCategories", categories().stream().filter(c -> "ENABLED".equals(c.getStatus()))
                    .collect(Collectors.toList()));
            return result;
        } finally {
            TenantContext.clear();
        }
    }

    public PageResult<Map<String, Object>> publicArticles(String tenantCode, int page, int size, Long categoryId) {
        Long tenantId = resolveTenant(tenantCode).getId();
        TenantContext.set(tenantId);
        try {
            Page<TenantArticle> result = articleMapper.selectPage(new Page<>(page, size),
                    Wrappers.<TenantArticle>lambdaQuery()
                            .eq(TenantArticle::getStatus, "PUBLISHED")
                            .eq(categoryId != null, TenantArticle::getCategoryId, categoryId)
                            .orderByDesc(TenantArticle::getPublishedAt));
            List<Map<String, Object>> records = result.getRecords().stream().map(article -> {
                Map<String, Object> map = new LinkedHashMap<>();
                map.put("id", article.getId());
                map.put("title", article.getTitle());
                map.put("titleEn", article.getTitleEn());
                map.put("summary", article.getSummary());
                map.put("cover", article.getCover());
                map.put("categoryId", article.getCategoryId());
                map.put("publishedAt", article.getPublishedAt());
                return map;
            }).collect(Collectors.toList());
            return PageResult.of(result.getTotal(), records);
        } finally {
            TenantContext.clear();
        }
    }

    public Map<String, Object> publicArticle(String tenantCode, Long id) {
        Long tenantId = resolveTenant(tenantCode).getId();
        TenantContext.set(tenantId);
        try {
            TenantArticle article = articleMapper.selectById(id);
            if (article == null || !"PUBLISHED".equals(article.getStatus())) {
                throw new BizException(ErrorCode.NOT_FOUND, "文章不存在或未发布");
            }
            TenantArticleCategory category = article.getCategoryId() == null ? null
                    : categoryMapper.selectById(article.getCategoryId());
            List<Map<String, Object>> related = articleMapper.selectList(Wrappers.<TenantArticle>lambdaQuery()
                            .eq(TenantArticle::getStatus, "PUBLISHED")
                            .ne(TenantArticle::getId, id)
                            .orderByDesc(TenantArticle::getPublishedAt).last("limit 3"))
                    .stream().map(item -> {
                        Map<String, Object> map = new LinkedHashMap<>();
                        map.put("id", item.getId());
                        map.put("title", item.getTitle());
                        map.put("summary", item.getSummary());
                        map.put("cover", item.getCover());
                        map.put("publishedAt", item.getPublishedAt());
                        return map;
                    }).collect(Collectors.toList());
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("article", article);
            result.put("categoryName", category == null ? null : category.getName());
            result.put("related", related);
            return result;
        } finally {
            TenantContext.clear();
        }
    }

    public Map<String, Object> publicStore(String tenantCode, Long id) {
        Long tenantId = resolveTenant(tenantCode).getId();
        TenantContext.set(tenantId);
        try {
            TenantStore store = storeMapper.selectById(id);
            if (store == null || !"ENABLED".equals(store.getStatus())) {
                throw new BizException(ErrorCode.NOT_FOUND, "门店不存在");
            }
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("store", store);
            result.put("courses", courseMapper.selectList(Wrappers.<TenantCourse>lambdaQuery()
                    .eq(TenantCourse::getStatus, "ENABLED")));
            result.put("coaches", coachMapper.selectList(Wrappers.<TenantCoach>lambdaQuery()
                    .eq(TenantCoach::getStatus, "ENABLED")
                    .eq(TenantCoach::getStoreId, id)));
            return result;
        } finally {
            TenantContext.clear();
        }
    }

    private PlatformTenant resolveTenant(String tenantCode) {
        PlatformTenant tenant = platformTenantMapper.selectOne(Wrappers.<PlatformTenant>lambdaQuery()
                .eq(PlatformTenant::getTenantCode, tenantCode));
        if (tenant == null) {
            throw new BizException(ErrorCode.TENANT_CODE_ERROR);
        }
        return tenant;
    }
}
