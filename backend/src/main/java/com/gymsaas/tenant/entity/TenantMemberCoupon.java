package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("tenant_member_coupon")
public class TenantMemberCoupon {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long couponId;
    private Long memberId;
    private String status;
    private Long orderId;
    private LocalDateTime receivedAt;
    private LocalDateTime usedAt;
}
