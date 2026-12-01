package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("tenant_card_type")
public class TenantCardType {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String name;
    private String cardType;
    private BigDecimal price;
    private BigDecimal originalPrice;
    private Integer validDays;
    private Integer totalTimes;
    private BigDecimal initAmount;
    private Integer lessonCount;
    private String courseScope;
    private String storeScope;
    private String description;
    private String status;
    private Integer sort;
    private LocalDateTime createdAt;
}
