package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("tenant_supplier_statement")
public class TenantSupplierStatement {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long supplierId;
    private String period;
    private BigDecimal systemAmount;
    private BigDecimal supplierAmount;
    private BigDecimal diffAmount;
    private String status;
    private String confirmRemark;
    private BigDecimal paidAmount;
    private String paymentNo;
    private String paymentRemark;
    private LocalDateTime paidAt;
    private LocalDateTime createdAt;
}
