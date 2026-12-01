package com.gymsaas.platform.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("platform_audit")
public class PlatformAudit {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String operatorType;
    private Long operatorId;
    private String operatorName;
    private String action;
    private String target;
    private String ip;
    private String detail;
    private LocalDateTime createdAt;
}
