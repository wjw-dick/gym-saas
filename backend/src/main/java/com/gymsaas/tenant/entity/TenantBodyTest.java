package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("tenant_body_test")
public class TenantBodyTest {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long memberId;
    private Long coachId;
    private LocalDate testDate;
    private BigDecimal height;
    private BigDecimal weight;
    private BigDecimal bodyFat;
    private BigDecimal muscle;
    private BigDecimal waist;
    private BigDecimal hip;
    private String photos;
    private String remark;
    private LocalDateTime createdAt;
}
