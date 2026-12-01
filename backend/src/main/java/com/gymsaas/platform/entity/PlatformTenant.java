package com.gymsaas.platform.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("platform_tenant")
public class PlatformTenant {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String tenantCode;
    private String tenantName;
    private String industry;
    private String contact;
    private String phone;
    private Long planId;
    private String status;
    private LocalDateTime expireAt;
    private Integer seatQuota;
    private Integer storeQuota;
    private Integer storageQuota;
    private Integer smsQuota;
    private Integer apiQuota;
    private BigDecimal storageUsed;
    private Integer smsUsed;
    private Long apiUsed;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    @TableLogic
    private Integer deleted;
}
