package com.gymsaas.payment.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("tenant_pay_config")
public class TenantPayConfig {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String channel;
    private String mode;
    private String appId;
    private String merchantId;
    private String apiKey;
    private String apiV3Key;
    private String certSerial;
    private String notifyUrl;
    private String status;
    private LocalDateTime updatedAt;
}
