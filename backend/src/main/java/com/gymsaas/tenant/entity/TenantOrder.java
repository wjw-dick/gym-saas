package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("tenant_order")
public class TenantOrder {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String orderNo;
    private Long memberId;
    private Long storeId;
    private String bizType;
    private Long bizId;
    private String title;
    private BigDecimal totalAmount;
    private BigDecimal discountAmount;
    private BigDecimal payAmount;
    private Long couponId;
    private String status;
    private String payChannel;
    private String payNo;
    private LocalDateTime paidAt;
    private String clientToken;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
