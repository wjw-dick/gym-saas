package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("tenant_param")
public class TenantParam {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String paramKey;
    private String paramValue;
    private String remark;
    private LocalDateTime updatedAt;
}
