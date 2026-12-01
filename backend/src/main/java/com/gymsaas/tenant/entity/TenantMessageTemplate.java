package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("tenant_message_template")
public class TenantMessageTemplate {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String node;
    private String channel;
    private String templateId;
    private String fieldMapping;
    private String status;
    private LocalDateTime createdAt;
}
