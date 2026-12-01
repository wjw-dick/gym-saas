package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("tenant_inspection_task")
public class TenantInspectionTask {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long planId;
    private Long storeId;
    private LocalDate dueDate;
    private String status;
    private Long inspectorId;
    private String inspectorName;
    private String photos;
    private String remark;
    private LocalDateTime doneAt;
    private LocalDateTime createdAt;
}
