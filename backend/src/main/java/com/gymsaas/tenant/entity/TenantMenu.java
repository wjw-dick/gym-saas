package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("tenant_menu")
public class TenantMenu {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String client;
    private Long parentId;
    private String name;
    private String path;
    private String component;
    private String icon;
    private Integer sort;
    private String roleCodes;
    private String status;
    private LocalDateTime createdAt;
}
