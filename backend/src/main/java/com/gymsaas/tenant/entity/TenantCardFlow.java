package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("tenant_card_flow")
public class TenantCardFlow {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long cardId;
    private Long memberId;
    private String bizType;
    private String bizNo;
    private BigDecimal changeAmount;
    private Integer changeTimes;
    private Integer changeLessons;
    private BigDecimal afterBalance;
    private Integer afterTimes;
    private Integer afterLessons;
    private Long operatorId;
    private String operatorName;
    private String remark;
    private LocalDateTime createdAt;
}
