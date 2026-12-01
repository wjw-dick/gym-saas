package com.gymsaas.open.filter;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gymsaas.common.api.ErrorCode;
import com.gymsaas.common.api.R;
import com.gymsaas.common.tenant.TenantContext;
import com.gymsaas.common.util.CryptoUtil;
import com.gymsaas.common.util.IpUtil;
import com.gymsaas.tenant.entity.TenantOpenApp;
import com.gymsaas.tenant.mapper.TenantOpenAppMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HexFormat;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
@RequiredArgsConstructor
public class OpenApiAuthFilter extends OncePerRequestFilter {

    private final TenantOpenAppMapper openAppMapper;
    private final CryptoUtil cryptoUtil;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !path(request).startsWith("/open/");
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
        String appKey = request.getHeader("X-App-Key");
        String timestamp = request.getHeader("X-Timestamp");
        String nonce = request.getHeader("X-Nonce");
        String sign = request.getHeader("X-Sign");
        if (isBlank(appKey) || isBlank(timestamp) || isBlank(nonce) || isBlank(sign)) {
            writeError(response, "缺少签名头 X-App-Key / X-Timestamp / X-Nonce / X-Sign");
            return;
        }
        try {
            long ts = Long.parseLong(timestamp);
            if (Math.abs(System.currentTimeMillis() - ts) > Duration.ofMinutes(5).toMillis()) {
                writeError(response, "请求时间戳超出允许范围");
                return;
            }
        } catch (NumberFormatException e) {
            writeError(response, "时间戳格式不正确");
            return;
        }
        TenantOpenApp app = openAppMapper.selectOne(Wrappers.<TenantOpenApp>lambdaQuery()
                .eq(TenantOpenApp::getAppKey, appKey).last("limit 1"));
        if (app == null || !"ENABLED".equals(app.getStatus())) {
            writeError(response, "应用不存在或已停用");
            return;
        }
        String ip = IpUtil.getIp(request);
        if (!ipAllowed(app.getIpWhitelist(), ip)) {
            writeError(response, "IP 不在白名单内");
            return;
        }
        String secret = cryptoUtil.decrypt(app.getAppSecret());
        if (secret == null) {
            secret = app.getAppSecret();
        }
        String expected = hmacSha256(secret, appKey + timestamp + nonce + request.getRequestURI());
        if (!expected.equalsIgnoreCase(sign)) {
            writeError(response, "签名不正确");
            return;
        }
        try {
            String nonceKey = "open:nonce:" + appKey + ":" + nonce;
            Boolean fresh = redisTemplate.opsForValue().setIfAbsent(nonceKey, "1", Duration.ofMinutes(5));
            if (Boolean.FALSE.equals(fresh)) {
                writeError(response, "重复的请求随机串");
                return;
            }
        } catch (Exception ignored) {
            // Redis 不可用时降级，不阻断开放接口
        }
        TenantContext.set(app.getTenantId());
        try {
            chain.doFilter(request, response);
        } finally {
            TenantContext.clear();
        }
    }

    private boolean ipAllowed(String whitelist, String ip) {
        if (whitelist == null || whitelist.isBlank()) {
            return true;
        }
        for (String allowed : whitelist.split(",")) {
            if (allowed.trim().equals(ip)) {
                return true;
            }
        }
        return false;
    }

    private String hmacSha256(String secret, String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("签名计算失败", e);
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private void writeError(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(
                R.fail(ErrorCode.UNAUTHORIZED.getCode(), message)));
    }
}
