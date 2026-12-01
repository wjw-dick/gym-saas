package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("tenant_wechat_tag")
public class TenantWechatTag {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long tagId;
    private String name;
    private Integer fanCount;
}
