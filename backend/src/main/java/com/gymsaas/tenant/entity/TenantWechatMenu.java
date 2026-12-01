package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("tenant_wechat_menu")
public class TenantWechatMenu {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long parentId;
    private String name;
    private String menuType;
    private String menuKey;
    private String url;
    private String appId;
    private String pagePath;
    private Integer sort;
    private String status;
    private LocalDateTime createdAt;
}
