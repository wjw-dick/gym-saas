package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("tenant_pt_record")
public class TenantPtRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long appointmentId;
    private Long memberId;
    private Long coachId;
    private String content;
    private String bodyTestJson;
    private String photos;
    private LocalDateTime createdAt;
}
