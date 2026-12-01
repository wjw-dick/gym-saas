package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("tenant_booking")
public class TenantBooking {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long scheduleId;
    private Long memberId;
    private Long memberCardId;
    private String bookingType;
    private String status;
    private Integer waitlistNo;
    private String qrCode;
    private LocalDateTime checkedInAt;
    private String cancelReason;
    private String rejectReason;
    private LocalDateTime alternativeTime;
    private LocalDateTime confirmedAt;
    private String createType;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
