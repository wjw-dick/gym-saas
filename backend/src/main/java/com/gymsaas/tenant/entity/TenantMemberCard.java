package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("tenant_member_card")
public class TenantMemberCard {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long memberId;
    private Long cardTypeId;
    private String cardNo;
    private String cardType;
    private BigDecimal balance;
    private Integer remainTimes;
    private Integer totalTimes;
    private Integer remainLessons;
    private Integer totalLessons;
    private LocalDate startDate;
    private LocalDate expireDate;
    private String status;
    private Integer frozenDays;
    private Long sourceCardId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
