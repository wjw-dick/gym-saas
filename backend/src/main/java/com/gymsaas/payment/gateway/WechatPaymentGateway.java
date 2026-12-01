package com.gymsaas.payment.gateway;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.gymsaas.common.api.BizException;
import com.gymsaas.common.api.ErrorCode;
import com.gymsaas.common.tenant.TenantContext;
import com.gymsaas.payment.entity.PlatformPayConfig;
import com.gymsaas.payment.entity.TenantPayConfig;
import com.gymsaas.payment.mapper.PlatformPayConfigMapper;
import com.gymsaas.payment.mapper.TenantPayConfigMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 微信支付 JSAPI。
 * 当前已落地配置模型与 JSAPI 参数结构，真实下单/退款/验签需在拿到商户号与 API v3 证书后补齐。
 * 未配置时明确报错，禁止静默降级为已支付。
 */
@Component
@RequiredArgsConstructor
public class WechatPaymentGateway implements PaymentGateway {

    private final TenantPayConfigMapper tenantConfigMapper;
    private final PlatformPayConfigMapper platformConfigMapper;

    @Override
    public String channel() {
        return "WECHAT";
    }

    @Override
    public boolean mock() {
        return false;
    }

    @Override
    public PrepayResult prepay(PrepayCommand command) {
        PayConfig config = resolveConfig();
        throw new BizException(ErrorCode.PAYMENT_NOT_CONFIGURED,
                "微信支付已预留（AppID " + config.appId() + " / 商户号 " + config.merchantId()
                        + "），请补齐 API v3 证书后启用真实 JSAPI 下单");
    }

    @Override
    public RefundResult refund(RefundCommand command) {
        resolveConfig();
        throw new BizException(ErrorCode.PAYMENT_NOT_CONFIGURED,
                "微信退款已预留，请补齐 API v3 证书与退款回调后启用");
    }

    @Override
    public NotifyPayload parseNotify(String rawBody, Map<String, String> headers) {
        resolveConfig();
        throw new BizException(ErrorCode.PAYMENT_NOT_CONFIGURED,
                "微信支付回调验签待启用，当前环境不允许跳过验签");
    }

    private PayConfig resolveConfig() {
        Long tenantId = TenantContext.require();
        TenantPayConfig tenantConfig = tenantConfigMapper.selectOne(Wrappers.<TenantPayConfig>lambdaQuery()
                .eq(TenantPayConfig::getTenantId, tenantId)
                .eq(TenantPayConfig::getChannel, "WECHAT").last("limit 1"));
        if (tenantConfig != null && "SELF".equals(tenantConfig.getMode())
                && "ENABLED".equals(tenantConfig.getStatus())
                && notBlank(tenantConfig.getAppId()) && notBlank(tenantConfig.getMerchantId())) {
            return new PayConfig(tenantConfig.getAppId(), tenantConfig.getMerchantId());
        }
        PlatformPayConfig platformConfig = platformConfigMapper.selectOne(Wrappers.<PlatformPayConfig>lambdaQuery()
                .eq(PlatformPayConfig::getChannel, "WECHAT").last("limit 1"));
        if (platformConfig != null && "ENABLED".equals(platformConfig.getStatus())
                && notBlank(platformConfig.getAppId()) && notBlank(platformConfig.getMerchantId())) {
            return new PayConfig(platformConfig.getAppId(), platformConfig.getMerchantId());
        }
        throw new BizException(ErrorCode.PAYMENT_NOT_CONFIGURED,
                "微信支付未配置：请在系统配置维护平台统一商户号，或为该租户上传独立商户号");
    }

    private boolean notBlank(String value) {
        return value != null && !value.isBlank();
    }

    private record PayConfig(String appId, String merchantId) {
    }
}
