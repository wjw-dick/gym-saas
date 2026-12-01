package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("tenant_inspection_plan")
public class TenantInspectionPlan {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long storeId;
    private String name;
    private String cycleType;
    private String equipmentIds;
    private LocalDate nextDate;
    private String status;
    private LocalDateTime createdAt;
}
