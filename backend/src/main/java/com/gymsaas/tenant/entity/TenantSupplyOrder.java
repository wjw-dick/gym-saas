package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("tenant_supply_order")
public class TenantSupplyOrder {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long supplierId;
    private Long purchaseOrderId;
    private String orderNo;
    private BigDecimal amount;
    private String status;
    private String remark;
    private LocalDateTime createdAt;
}
