package com.gymsaas.tenant.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gymsaas.tenant.entity.TenantAccessLog;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface TenantAccessLogMapper extends BaseMapper<TenantAccessLog> {
}
