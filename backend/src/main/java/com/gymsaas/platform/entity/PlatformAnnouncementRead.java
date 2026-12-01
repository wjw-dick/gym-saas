package com.gymsaas.platform.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("platform_announcement_read")
public class PlatformAnnouncementRead {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long announcementId;
    private Long tenantId;
    private Long accountId;
    private LocalDateTime readAt;
}
