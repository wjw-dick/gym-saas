package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("tenant_schedule")
public class TenantSchedule {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long storeId;
    private Long courseId;
    private Long coachId;
    private String title;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer quota;
    private Integer bookedCount;
    private Integer waitlistEnabled;
    private Integer waitlistLimit;
    private Integer waitConfirmMinutes;
    private Integer cancelHours;
    private String room;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
