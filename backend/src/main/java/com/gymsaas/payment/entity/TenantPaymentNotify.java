package com.gymsaas.payment.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("tenant_payment_notify")
public class TenantPaymentNotify {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String channel;
    private String outTradeNo;
    private String tradeNo;
    private BigDecimal amount;
    private String status;
    private String rawJson;
    private LocalDateTime createdAt;
    private LocalDateTime processedAt;
}
