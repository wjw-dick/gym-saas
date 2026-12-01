package com.gymsaas.platform.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("platform_account")
public class PlatformAccount {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String loginName;
    private String password;
    private String name;
    private String roleCode;
    private String status;
    private String mfaSecret;
    private LocalDateTime lastLoginAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
