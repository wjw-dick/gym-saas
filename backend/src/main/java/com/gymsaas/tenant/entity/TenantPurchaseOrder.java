package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("tenant_purchase_order")
public class TenantPurchaseOrder {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long supplierId;
    private String orderNo;
    private BigDecimal amount;
    private String status;
    private LocalDateTime createdAt;
}
