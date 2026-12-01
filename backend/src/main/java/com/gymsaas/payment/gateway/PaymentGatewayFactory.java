package com.gymsaas.payment.gateway;

import com.gymsaas.common.api.BizException;
import com.gymsaas.common.api.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PaymentGatewayFactory {

    private final MockPaymentGateway mockPaymentGateway;
    private final WechatPaymentGateway wechatPaymentGateway;
    private final AlipayPaymentGateway alipayPaymentGateway;

    @Value("${gym.pay.mock:true}")
    private boolean mockEnabled;

    public PaymentGateway get(String channel) {
        String normalized = channel == null ? "MOCK" : channel.toUpperCase();
        if (mockEnabled || "MOCK".equals(normalized) || "OFFLINE".equals(normalized)) {
            return mockPaymentGateway;
        }
        return switch (normalized) {
            case "WECHAT", "WECHAT_JSAPI" -> wechatPaymentGateway;
            case "ALIPAY" -> alipayPaymentGateway;
            default -> throw new BizException(ErrorCode.PARAM_ERROR, "不支持的支付渠道：" + channel);
        };
    }

    public boolean isMock() {
        return mockEnabled;
    }
}
