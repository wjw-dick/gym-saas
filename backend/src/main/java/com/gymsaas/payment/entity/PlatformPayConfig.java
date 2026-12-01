package com.gymsaas.payment.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("platform_pay_config")
public class PlatformPayConfig {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String channel;
    private String mode;
    private String appId;
    private String merchantId;
    private String apiKey;
    private String apiV3Key;
    private String notifyUrl;
    private String status;
    private LocalDateTime updatedAt;
}
