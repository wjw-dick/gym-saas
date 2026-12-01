package com.gymsaas.common.tenant;

import com.gymsaas.platform.entity.PlatformTenant;
import com.gymsaas.platform.mapper.PlatformTenantMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * 租户状态守卫：token 每次请求校验租户五态；60 秒本地缓存 + 平台变更即时失效。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TenantGuardService {

    private final PlatformTenantMapper tenantMapper;
    private final StringRedisTemplate redisTemplate;

    public String status(Long tenantId) {
        String key = cacheKey(tenantId);
        try {
            String cached = redisTemplate.opsForValue().get(key);
            if (cached != null) {
                return cached;
            }
        } catch (Exception ignored) {
            // Redis 不可用时直接查库
        }
        PlatformTenant tenant = tenantMapper.selectById(tenantId);
        String status;
        if (tenant == null) {
            status = "MISSING";
        } else if ("ARCHIVED".equals(tenant.getStatus())) {
            status = "ARCHIVED";
        } else if (tenant.getExpireAt() != null && tenant.getExpireAt().isBefore(LocalDateTime.now())
                && !"DISABLED".equals(tenant.getStatus())) {
            status = "EXPIRED";
        } else {
            status = tenant.getStatus();
        }
        try {
            redisTemplate.opsForValue().set(key, status, Duration.ofSeconds(60));
        } catch (Exception e) {
            log.debug("写入租户状态缓存失败", e);
        }
        return status;
    }

    public void evict(Long tenantId) {
        try {
            redisTemplate.delete(cacheKey(tenantId));
        } catch (Exception ignored) {
            // 缓存失效失败最多延迟 60 秒
        }
    }

    private String cacheKey(Long tenantId) {
        return "tenant:status:" + tenantId;
    }
}
