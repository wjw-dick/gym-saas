package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("tenant_wechat_template")
public class TenantWechatTemplate {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String templateId;
    private String title;
    private String content;
    private String example;
    private String status;
    private LocalDateTime createdAt;
}
