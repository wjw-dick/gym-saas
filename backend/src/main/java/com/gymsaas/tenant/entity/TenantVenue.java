package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("tenant_venue")
public class TenantVenue {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long storeId;
    private String name;
    private String venueType;
    private BigDecimal peakPrice;
    private BigDecimal offpeakPrice;
    private String openTime;
    private String closeTime;
    private String description;
    private String images;
    private String status;
    private LocalDateTime createdAt;
}
