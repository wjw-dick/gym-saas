package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("tenant_wechat_draft")
public class TenantWechatDraft {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String title;
    private String author;
    private String digest;
    private String cover;
    private String content;
    private String sourceUrl;
    private String status;
    private LocalDateTime createdAt;
}
