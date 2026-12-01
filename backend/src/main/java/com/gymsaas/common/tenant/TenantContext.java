package com.gymsaas.common.tenant;

import com.gymsaas.common.api.BizException;
import com.gymsaas.common.api.ErrorCode;

public final class TenantContext {
    private static final ThreadLocal<Long> TENANT_ID = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void set(Long tenantId) {
        TENANT_ID.set(tenantId);
    }

    public static Long get() {
        return TENANT_ID.get();
    }

    public static Long require() {
        Long tenantId = TENANT_ID.get();
        if (tenantId == null) {
            throw new BizException(ErrorCode.FORBIDDEN, "缺少租户上下文");
        }
        return tenantId;
    }

    public static void clear() {
        TENANT_ID.remove();
    }
}
