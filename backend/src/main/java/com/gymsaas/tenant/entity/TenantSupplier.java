package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("tenant_supplier")
public class TenantSupplier {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String name;
    private String contact;
    private String phone;
    private Integer accountTerm;
    private String settleType;
    private String qualification;
    private BigDecimal rating;
    private String status;
    private LocalDateTime createdAt;
}
