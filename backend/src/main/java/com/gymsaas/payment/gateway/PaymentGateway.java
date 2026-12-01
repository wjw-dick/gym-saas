package com.gymsaas.payment.gateway;

import java.math.BigDecimal;
import java.util.Map;

public interface PaymentGateway {

    String channel();

    boolean mock();

    PrepayResult prepay(PrepayCommand command);

    RefundResult refund(RefundCommand command);

    NotifyPayload parseNotify(String rawBody, Map<String, String> headers);

    record PrepayCommand(Long tenantId, String orderNo, BigDecimal amount,
                         String description, String openid, String clientIp) {
    }

    record PrepayResult(boolean mock, String appId, String timeStamp, String nonceStr,
                        String packageValue, String signType, String paySign, String prepayId) {
    }

    record RefundCommand(Long tenantId, String orderNo, String refundNo,
                         BigDecimal amount, BigDecimal totalAmount, String reason) {
    }

    record RefundResult(boolean success, boolean processing, String channelRefundNo, String message) {
    }

    record NotifyPayload(String outTradeNo, String tradeNo, BigDecimal amount, String status, String raw) {
    }
}
