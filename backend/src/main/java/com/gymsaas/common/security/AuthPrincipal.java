package com.gymsaas.common.security;

public record AuthPrincipal(
        Long id,
        String type,
        Long tenantId,
        String tenantCode,
        String name,
        String role,
        Long storeId
) {
    public boolean isPlatform() {
        return "PLATFORM".equals(type);
    }

    public boolean isTenant() {
        return "TENANT".equals(type);
    }

    public boolean isMember() {
        return "MEMBER".equals(type);
    }
}
