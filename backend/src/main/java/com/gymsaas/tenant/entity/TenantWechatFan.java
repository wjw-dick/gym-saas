package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("tenant_wechat_fan")
public class TenantWechatFan {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String openid;
    private String unionid;
    private String nickname;
    private String avatar;
    private String tags;
    private Integer subscribed;
    private String remark;
    private LocalDateTime subscribedAt;
}
