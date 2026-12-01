package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("tenant_coach")
public class TenantCoach {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long storeId;
    private String name;
    private String phone;
    private String avatar;
    private String specialties;
    private String certificates;
    private String intro;
    private BigDecimal rating;
    private String status;
    private LocalDateTime createdAt;
}
