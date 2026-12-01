package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("tenant_wechat_material")
public class TenantWechatMaterial {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String mediaType;
    private String name;
    private String url;
    private String mediaId;
    private Long size;
    private LocalDateTime createdAt;
}
