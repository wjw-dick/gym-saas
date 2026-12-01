package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("tenant_wechat_account")
public class TenantWechatAccount {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String appType;
    private String appName;
    private String appId;
    @JsonIgnore
    private String appSecret;
    @JsonIgnore
    private String token;
    @JsonIgnore
    private String aesKey;
    private String serverUrl;
    private String status;
    private LocalDateTime createdAt;
}
