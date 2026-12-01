package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("tenant_refund")
public class TenantRefund {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String refundNo;
    private Long orderId;
    private Long memberId;
    private BigDecimal amount;
    private String reason;
    private String status;
    private String channelRefundNo;
    private String failReason;
    private Long approverId;
    private String approverName;
    private LocalDateTime approvedAt;
    private String remark;
    private LocalDateTime createdAt;
}
