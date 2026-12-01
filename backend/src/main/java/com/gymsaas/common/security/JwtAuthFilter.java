package com.gymsaas.common.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gymsaas.common.api.ErrorCode;
import com.gymsaas.common.api.R;
import com.gymsaas.common.tenant.TenantContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final ObjectMapper objectMapper;
    private final com.gymsaas.common.tenant.TenantGuardService tenantGuardService;

    public JwtAuthFilter(JwtService jwtService, ObjectMapper objectMapper,
                         com.gymsaas.common.tenant.TenantGuardService tenantGuardService) {
        this.jwtService = jwtService;
        this.objectMapper = objectMapper;
        this.tenantGuardService = tenantGuardService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = path(request);
        return path.startsWith("/open/") || path.startsWith("/site/") || path.startsWith("/files/")
                || path.startsWith("/pay/notify/")
                || path.endsWith("/auth/login") || path.endsWith("/auth/sms-code")
                || path.endsWith("/auth/wx-login")
                || path.startsWith("/v3/api-docs") || path.startsWith("/swagger-ui")
                || path.startsWith("/actuator");
    }

    private String path(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String context = request.getContextPath();
        return context != null && !context.isEmpty() && uri.startsWith(context)
                ? uri.substring(context.length()) : uri;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            chain.doFilter(request, response);
            return;
        }
        try {
            AuthPrincipal principal = jwtService.parse(header.substring(7));
            String path = path(request);
            if ((path.startsWith("/platform/") && !principal.isPlatform())
                    || (path.startsWith("/tenant/") && !principal.isTenant())
                    || (path.startsWith("/app/") && !principal.isMember())
                    || (path.startsWith("/supplier/") && !"SUPPLIER".equals(principal.type()))
                    || (path.startsWith("/channel/") && !"CHANNEL".equals(principal.type()))) {
                writeError(response, HttpServletResponse.SC_FORBIDDEN, ErrorCode.FORBIDDEN.getCode(), "账号类型无权访问该端接口");
                return;
            }
            if (!principal.isPlatform() && principal.tenantId() != null) {
                String tenantStatus = tenantGuardService.status(principal.tenantId());
                if (!List.of("TRIAL", "NORMAL", "CREDIT_HOLD").contains(tenantStatus)) {
                    ErrorCode errorCode = "DISABLED".equals(tenantStatus)
                            ? ErrorCode.TENANT_DISABLED : ErrorCode.TENANT_EXPIRED;
                    writeError(response, HttpServletResponse.SC_FORBIDDEN, errorCode.getCode(),
                            "MISSING".equals(tenantStatus) ? "租户不存在或已删除" : errorCode.getMessage());
                    return;
                }
                if ("CREDIT_HOLD".equals(tenantStatus) && !"GET".equalsIgnoreCase(request.getMethod())) {
                    writeError(response, HttpServletResponse.SC_FORBIDDEN,
                            ErrorCode.TENANT_READONLY.getCode(), ErrorCode.TENANT_READONLY.getMessage());
                    return;
                }
            }
            AuthContext.set(principal);
            if (principal.tenantId() != null) {
                TenantContext.set(principal.tenantId());
            }
            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                    principal, null, List.of(new SimpleGrantedAuthority("ROLE_" + principal.type())));
            SecurityContextHolder.getContext().setAuthentication(authentication);
            chain.doFilter(request, response);
        } catch (Exception ex) {
            writeError(response, HttpServletResponse.SC_UNAUTHORIZED, ErrorCode.UNAUTHORIZED.getCode(), "登录已失效，请重新登录");
        } finally {
            AuthContext.clear();
            TenantContext.clear();
            SecurityContextHolder.clearContext();
        }
    }

    private void writeError(HttpServletResponse response, int status, int code, String message) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(R.fail(code, message)));
    }
}
