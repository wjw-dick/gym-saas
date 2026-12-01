package com.gymsaas.payment.gateway;

import com.gymsaas.common.api.BizException;
import com.gymsaas.common.api.ErrorCode;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class AlipayPaymentGateway implements PaymentGateway {

    @Override
    public String channel() {
        return "ALIPAY";
    }

    @Override
    public boolean mock() {
        return false;
    }

    @Override
    public PrepayResult prepay(PrepayCommand command) {
        throw new BizException(ErrorCode.PAYMENT_NOT_CONFIGURED,
                "支付宝支付已预留，当前版本先支持微信 JSAPI 与线下收款");
    }

    @Override
    public RefundResult refund(RefundCommand command) {
        throw new BizException(ErrorCode.PAYMENT_NOT_CONFIGURED,
                "支付宝退款已预留，当前版本先支持微信 JSAPI 与线下收款");
    }

    @Override
    public NotifyPayload parseNotify(String rawBody, Map<String, String> headers) {
        throw new BizException(ErrorCode.PAYMENT_NOT_CONFIGURED, "支付宝回调待接入");
    }
}
