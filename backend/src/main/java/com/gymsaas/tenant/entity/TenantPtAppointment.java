package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("tenant_pt_appointment")
public class TenantPtAppointment {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long memberId;
    private Long coachId;
    private Long storeId;
    private Long memberCardId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String status;
    private String rejectReason;
    private LocalDateTime alternativeTime;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
