package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("tenant_channel_report")
public class TenantChannelReport {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long channelId;
    private String reportNo;
    private String customerName;
    @JsonIgnore
    private String customerPhone;
    private BigDecimal amount;
    private String status;
    private BigDecimal commissionAmount;
    private String auditRemark;
    private LocalDateTime createdAt;
}
