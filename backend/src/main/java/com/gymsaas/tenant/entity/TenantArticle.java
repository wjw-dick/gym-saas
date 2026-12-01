package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("tenant_article")
public class TenantArticle {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long categoryId;
    private String title;
    private String titleEn;
    private String summary;
    private String content;
    private String contentEn;
    private String cover;
    private String seoTitle;
    private String seoKeywords;
    private String seoDescription;
    private String status;
    private LocalDateTime publishedAt;
    private LocalDateTime createdAt;
}
