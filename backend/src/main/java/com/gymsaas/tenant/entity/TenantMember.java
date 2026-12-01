package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("tenant_member")
public class TenantMember {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String memberNo;
    private String unionid;
    private String openid;
    private String name;
    private String gender;
    @JsonIgnore
    private String phone;
    private String phoneHash;
    private String phoneMask;
    private LocalDate birthday;
    private String avatar;
    private String source;
    private String tags;
    private Long storeId;
    private String emergencyContact;
    private String emergencyPhone;
    private String status;
    private Integer noShowCount;
    private LocalDateTime bookingLimitUntil;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    @TableLogic
    private Integer deleted;
}
