package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("tenant_wechat_msg")
public class TenantWechatMsg {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String openid;
    private String direction;
    private String msgType;
    private String content;
    private String errCode;
    private String errMsg;
    private String rawJson;
    private LocalDateTime createdAt;
}
