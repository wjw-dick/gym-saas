package com.gymsaas.payment.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.gymsaas.common.api.BizException;
import com.gymsaas.common.api.ErrorCode;
import com.gymsaas.common.tenant.TenantContext;
import com.gymsaas.common.util.CryptoUtil;
import com.gymsaas.payment.entity.PlatformPayConfig;
import com.gymsaas.payment.entity.TenantPayConfig;
import com.gymsaas.payment.mapper.PlatformPayConfigMapper;
import com.gymsaas.payment.mapper.TenantPayConfigMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PayConfigService {

    private final PlatformPayConfigMapper platformMapper;
    private final TenantPayConfigMapper tenantMapper;
    private final CryptoUtil cryptoUtil;

    public List<Map<String, Object>> platformConfigs() {
        return platformMapper.selectList(Wrappers.<PlatformPayConfig>lambdaQuery()
                        .orderByAsc(PlatformPayConfig::getChannel))
                .stream().map(this::toMap).collect(Collectors.toList());
    }

    public void savePlatform(PlatformPayConfig config) {
        if (config.getChannel() == null || config.getChannel().isBlank()) {
            throw new BizException(ErrorCode.PARAM_ERROR, "请选择支付渠道");
        }
        PlatformPayConfig exists = platformMapper.selectOne(Wrappers.<PlatformPayConfig>lambdaQuery()
                .eq(PlatformPayConfig::getChannel, config.getChannel()).last("limit 1"));
        if (exists == null) {
            config.setStatus(config.getStatus() == null ? "DISABLED" : config.getStatus());
            encryptSecrets(config);
            platformMapper.insert(config);
        } else {
            exists.setMode(config.getMode());
            exists.setAppId(config.getAppId());
            exists.setMerchantId(config.getMerchantId());
            exists.setNotifyUrl(config.getNotifyUrl());
            exists.setStatus(config.getStatus());
            if (notBlank(config.getApiKey())) exists.setApiKey(cryptoUtil.encrypt(config.getApiKey()));
            if (notBlank(config.getApiV3Key())) exists.setApiV3Key(cryptoUtil.encrypt(config.getApiV3Key()));
            platformMapper.updateById(exists);
        }
    }

    public List<Map<String, Object>> tenantConfigs() {
        return tenantMapper.selectList(Wrappers.<TenantPayConfig>lambdaQuery()
                        .eq(TenantPayConfig::getTenantId, TenantContext.require())
                        .orderByAsc(TenantPayConfig::getChannel))
                .stream().map(this::toTenantMap).collect(Collectors.toList());
    }

    public void saveTenant(TenantPayConfig config) {
        if (config.getChannel() == null || config.getChannel().isBlank()) {
            throw new BizException(ErrorCode.PARAM_ERROR, "请选择支付渠道");
        }
        Long tenantId = TenantContext.require();
        TenantPayConfig exists = tenantMapper.selectOne(Wrappers.<TenantPayConfig>lambdaQuery()
                .eq(TenantPayConfig::getTenantId, tenantId)
                .eq(TenantPayConfig::getChannel, config.getChannel()).last("limit 1"));
        if (exists == null) {
            config.setTenantId(tenantId);
            config.setStatus(config.getStatus() == null ? "DISABLED" : config.getStatus());
            encryptTenantSecrets(config);
            tenantMapper.insert(config);
        } else {
            exists.setMode(config.getMode());
            exists.setAppId(config.getAppId());
            exists.setMerchantId(config.getMerchantId());
            exists.setCertSerial(config.getCertSerial());
            exists.setNotifyUrl(config.getNotifyUrl());
            exists.setStatus(config.getStatus());
            if (notBlank(config.getApiKey())) exists.setApiKey(cryptoUtil.encrypt(config.getApiKey()));
            if (notBlank(config.getApiV3Key())) exists.setApiV3Key(cryptoUtil.encrypt(config.getApiV3Key()));
            tenantMapper.updateById(exists);
        }
    }

    private void encryptSecrets(PlatformPayConfig config) {
        if (notBlank(config.getApiKey())) config.setApiKey(cryptoUtil.encrypt(config.getApiKey()));
        if (notBlank(config.getApiV3Key())) config.setApiV3Key(cryptoUtil.encrypt(config.getApiV3Key()));
    }

    private void encryptTenantSecrets(TenantPayConfig config) {
        if (notBlank(config.getApiKey())) config.setApiKey(cryptoUtil.encrypt(config.getApiKey()));
        if (notBlank(config.getApiV3Key())) config.setApiV3Key(cryptoUtil.encrypt(config.getApiV3Key()));
    }

    private Map<String, Object> toMap(PlatformPayConfig config) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", config.getId());
        map.put("channel", config.getChannel());
        map.put("mode", config.getMode());
        map.put("appId", config.getAppId());
        map.put("merchantId", config.getMerchantId());
        map.put("notifyUrl", config.getNotifyUrl());
        map.put("status", config.getStatus());
        map.put("secretConfigured", notBlank(config.getApiKey()));
        return map;
    }

    private Map<String, Object> toTenantMap(TenantPayConfig config) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", config.getId());
        map.put("channel", config.getChannel());
        map.put("mode", config.getMode());
        map.put("appId", config.getAppId());
        map.put("merchantId", config.getMerchantId());
        map.put("certSerial", config.getCertSerial());
        map.put("notifyUrl", config.getNotifyUrl());
        map.put("status", config.getStatus());
        map.put("secretConfigured", notBlank(config.getApiKey()));
        return map;
    }

    private boolean notBlank(String value) {
        return value != null && !value.isBlank();
    }
}
