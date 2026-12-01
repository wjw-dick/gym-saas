package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("tenant_channel_withdrawal")
public class TenantChannelWithdrawal {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long channelId;
    private String withdrawNo;
    private BigDecimal amount;
    private String status;
    private String accountName;
    private String accountNo;
    private String bankName;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime paidAt;
}
