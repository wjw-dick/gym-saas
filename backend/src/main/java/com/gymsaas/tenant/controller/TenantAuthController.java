package com.gymsaas.tenant.controller;

import com.gymsaas.common.api.R;
import com.gymsaas.tenant.service.TenantAuthService;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/tenant/auth")
@RequiredArgsConstructor
public class TenantAuthController {

    private final TenantAuthService authService;

    public record LoginReq(@NotBlank(message = "请输入租户编码") String tenantCode,
                           @NotBlank(message = "请输入登录名") String loginName,
                           @NotBlank(message = "请输入密码") String password) {
    }

    @PostMapping("/login")
    public R<Map<String, Object>> login(@Validated @RequestBody LoginReq req) {
        return R.ok(authService.login(req.tenantCode(), req.loginName(), req.password()));
    }
}
