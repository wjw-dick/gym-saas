package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("tenant_channel")
public class TenantChannel {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long parentId;
    private String name;
    private String contact;
    private String phone;
    private Integer level;
    private Long storeId;
    private BigDecimal commissionRate;
    private BigDecimal creditLimit;
    private BigDecimal creditUsed;
    private String promoCode;
    private String status;
    private LocalDateTime createdAt;
}
