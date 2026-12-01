package com.gymsaas.common.security;

import com.gymsaas.common.api.BizException;
import com.gymsaas.common.api.ErrorCode;

public final class AuthContext {
    private static final ThreadLocal<AuthPrincipal> HOLDER = new ThreadLocal<>();

    private AuthContext() {
    }

    public static void set(AuthPrincipal principal) {
        HOLDER.set(principal);
    }

    public static AuthPrincipal get() {
        return HOLDER.get();
    }

    public static AuthPrincipal require() {
        AuthPrincipal principal = HOLDER.get();
        if (principal == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        return principal;
    }

    public static Long tenantId() {
        AuthPrincipal principal = require();
        return principal.tenantId();
    }

    public static Long storeId() {
        return require().storeId();
    }

    public static Long accountId() {
        return require().id();
    }

    public static String role() {
        return require().role();
    }

    public static boolean hasRole(String... roles) {
        AuthPrincipal principal = HOLDER.get();
        if (principal == null) {
            return false;
        }
        for (String role : roles) {
            if (role.equals(principal.role())) {
                return true;
            }
        }
        return false;
    }

    public static void requireRole(String... roles) {
        if (!hasRole(roles)) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
    }

    /** 门店级数据权限：管理员/财务可见全租户，店长/前台仅本店 */
    public static Long scopedStoreId() {
        AuthPrincipal principal = require();
        if (hasRole("ADMIN", "FINANCE", "PLATFORM_SUPER")) {
            return null;
        }
        return principal.storeId();
    }

    public static void clear() {
        HOLDER.remove();
    }
}
