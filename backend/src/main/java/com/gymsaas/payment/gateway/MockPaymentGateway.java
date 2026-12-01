package com.gymsaas.payment.gateway;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gymsaas.common.api.BizException;
import com.gymsaas.common.api.ErrorCode;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

/**
 * 本地与演示环境支付网关：返回与 JSAPI 一致的参数结构，便于 H5/小程序直接联调。
 */
@Component
public class MockPaymentGateway implements PaymentGateway {

    private final ObjectMapper objectMapper;

    public MockPaymentGateway(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public String channel() {
        return "MOCK";
    }

    @Override
    public boolean mock() {
        return true;
    }

    @Override
    public PrepayResult prepay(PrepayCommand command) {
        String prepayId = "mock_prepay_" + command.orderNo();
        String nonce = UUID.randomUUID().toString().replace("-", "");
        return new PrepayResult(true, "wx_mock_appid",
                String.valueOf(System.currentTimeMillis() / 1000), nonce,
                "prepay_id=" + prepayId, "RSA", "MOCK_SIGN_" + nonce, prepayId);
    }

    @Override
    public RefundResult refund(RefundCommand command) {
        return new RefundResult(true, false, "mock_refund_" + command.refundNo(), "模拟退款成功");
    }

    @Override
    public NotifyPayload parseNotify(String rawBody, Map<String, String> headers) {
        try {
            Map<String, Object> body = objectMapper.readValue(rawBody, new TypeReference<>() {
            });
            String outTradeNo = String.valueOf(body.get("out_trade_no"));
            String tradeNo = String.valueOf(body.getOrDefault("trade_no", "MOCK" + System.currentTimeMillis()));
            Object amountObj = body.get("amount");
            BigDecimal amount = amountObj == null ? BigDecimal.ZERO : new BigDecimal(String.valueOf(amountObj));
            return new NotifyPayload(outTradeNo, tradeNo, amount,
                    String.valueOf(body.getOrDefault("status", "SUCCESS")), rawBody);
        } catch (Exception e) {
            throw new BizException(ErrorCode.PAYMENT_NOTIFY_INVALID, "回调报文格式不正确");
        }
    }
}
