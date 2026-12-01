package com.gymsaas.platform.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("platform_init_template")
public class PlatformInitTemplate {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String templateName;
    private String rolesJson;
    private String menusJson;
    private String paramsJson;
    private String status;
    private LocalDateTime createdAt;
}
