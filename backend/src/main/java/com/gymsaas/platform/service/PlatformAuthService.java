package com.gymsaas.platform.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.gymsaas.common.api.BizException;
import com.gymsaas.common.api.ErrorCode;
import com.gymsaas.common.security.AuthPrincipal;
import com.gymsaas.common.security.JwtService;
import com.gymsaas.platform.entity.PlatformAccount;
import com.gymsaas.platform.mapper.PlatformAccountMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PlatformAuthService {

    private final PlatformAccountMapper accountMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public Map<String, Object> login(String loginName, String password) {
        PlatformAccount account = accountMapper.selectOne(
                Wrappers.<PlatformAccount>lambdaQuery().eq(PlatformAccount::getLoginName, loginName));
        if (account == null || !passwordEncoder.matches(password, account.getPassword())) {
            throw new BizException(ErrorCode.LOGIN_FAILED);
        }
        if (!"ENABLED".equals(account.getStatus())) {
            throw new BizException(ErrorCode.ACCOUNT_DISABLED);
        }
        account.setLastLoginAt(LocalDateTime.now());
        accountMapper.updateById(account);

        AuthPrincipal principal = new AuthPrincipal(account.getId(), "PLATFORM", null, null,
                account.getName(), account.getRoleCode(), null);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("token", jwtService.createToken(principal));
        result.put("expiresIn", jwtService.getExpireSeconds());
        result.put("user", Map.of("id", account.getId(), "name", account.getName(),
                "role", account.getRoleCode(), "type", "PLATFORM"));
        return result;
    }
}
