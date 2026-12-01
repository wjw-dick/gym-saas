package com.gymsaas.platform.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("platform_plan")
public class PlatformPlan {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String planName;
    private BigDecimal price;
    private Integer seatNum;
    private Integer storeNum;
    private Integer storageGb;
    private Integer smsNum;
    private Integer apiNum;
    private BigDecimal seatPrice;
    private BigDecimal storagePrice;
    private BigDecimal smsPrice;
    private BigDecimal apiPrice;
    private String billingCycle;
    private String status;
    private String description;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
