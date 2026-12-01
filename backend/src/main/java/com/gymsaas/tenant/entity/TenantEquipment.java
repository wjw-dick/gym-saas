package com.gymsaas.tenant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("tenant_equipment")
public class TenantEquipment {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long storeId;
    private String name;
    private String brand;
    private Integer quantity;
    private LocalDate purchaseDate;
    private LocalDate warrantyUntil;
    private String location;
    private String status;
    private String remark;
    private LocalDateTime createdAt;
}
