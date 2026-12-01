package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("tenant_wechat_publish")
public class TenantWechatPublish {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long draftId;
    private String status;
    private String failReason;
    private LocalDateTime publishedAt;
}
