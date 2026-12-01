package com.gymsaas.platform.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("platform_bill")
public class PlatformBill {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String billNo;
    private Long tenantId;
    private String period;
    private String itemsJson;
    private BigDecimal amount;
    private String status;
    private LocalDateTime paidAt;
    private LocalDateTime createdAt;
}
