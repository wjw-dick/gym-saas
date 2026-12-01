package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("tenant_course")
public class TenantCourse {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String name;
    private String courseType;
    private Integer duration;
    private String difficulty;
    private Integer consumeTimes;
    private String applicableCardTypes;
    private String cover;
    private String description;
    private String status;
    private LocalDateTime createdAt;
}
