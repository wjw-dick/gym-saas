package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("tenant_venue_slot")
public class TenantVenueSlot {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long venueId;
    private LocalDate slotDate;
    private String startTime;
    private String endTime;
    private BigDecimal price;
    private String status;
    private Long orderId;
    private Long memberId;
    private LocalDateTime holdExpireAt;
    private LocalDateTime createdAt;
}
