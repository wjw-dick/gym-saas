package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("tenant_wechat_autoreply")
public class TenantWechatAutoreply {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String replyType;
    private String keyword;
    private String content;
    private String status;
}
