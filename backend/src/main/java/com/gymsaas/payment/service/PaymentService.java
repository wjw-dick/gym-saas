package com.gymsaas.payment.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.gymsaas.common.api.BizException;
import com.gymsaas.common.api.ErrorCode;
import com.gymsaas.common.tenant.TenantContext;
import com.gymsaas.payment.entity.TenantPaymentNotify;
import com.gymsaas.payment.gateway.PaymentGateway;
import com.gymsaas.payment.gateway.PaymentGatewayFactory;
import com.gymsaas.payment.mapper.TenantPaymentNotifyMapper;
import com.gymsaas.platform.entity.PlatformTenant;
import com.gymsaas.platform.mapper.PlatformTenantMapper;
import com.gymsaas.tenant.entity.TenantOrder;
import com.gymsaas.tenant.entity.TenantPayLog;
import com.gymsaas.tenant.mapper.TenantOrderMapper;
import com.gymsaas.tenant.mapper.TenantPayLogMapper;
import com.gymsaas.tenant.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final TenantOrderMapper orderMapper;
    private final TenantPayLogMapper payLogMapper;
    private final TenantPaymentNotifyMapper notifyMapper;
    private final PlatformTenantMapper platformTenantMapper;
    private final PaymentGatewayFactory gatewayFactory;
    private final OrderService orderService;

    @Transactional
    public Map<String, Object> prepay(Long orderId, Long memberId, String channel, String openid) {
        TenantOrder order = requireMemberOrder(orderId, memberId);
        if ("PAID".equals(order.getStatus()) || "PARTIAL_REFUND".equals(order.getStatus())) {
            throw new BizException(ErrorCode.ORDER_STATUS_ERROR, "订单已支付，无需重复下单");
        }
        if (!"PENDING".equals(order.getStatus()) && !"PAYING".equals(order.getStatus())) {
            throw new BizException(ErrorCode.ORDER_STATUS_ERROR, "订单状态不允许发起支付");
        }
        String payChannel = channel == null || channel.isBlank() ? "WECHAT" : channel.toUpperCase();
        PaymentGateway gateway = gatewayFactory.get(payChannel);
        PaymentGateway.PrepayResult prepay = gateway.prepay(new PaymentGateway.PrepayCommand(
                order.getTenantId(), order.getOrderNo(), order.getPayAmount(), order.getTitle(), openid, null));

        orderMapper.update(null, Wrappers.<TenantOrder>lambdaUpdate()
                .eq(TenantOrder::getId, orderId)
                .in(TenantOrder::getStatus, "PENDING", "PAYING")
                .set(TenantOrder::getStatus, "PAYING")
                .set(TenantOrder::getPayChannel, payChannel));
        writePayLog(order, payChannel, "PREPAY", null);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("orderId", order.getId());
        result.put("orderNo", order.getOrderNo());
        result.put("amount", order.getPayAmount());
        result.put("channel", payChannel);
        result.put("mock", prepay.mock());
        result.put("appId", prepay.appId());
        result.put("timeStamp", prepay.timeStamp());
        result.put("nonceStr", prepay.nonceStr());
        result.put("package", prepay.packageValue());
        result.put("signType", prepay.signType());
        result.put("paySign", prepay.paySign());
        result.put("prepayId", prepay.prepayId());
        return result;
    }

    @Transactional
    public TenantOrder mockPay(Long orderId, Long memberId) {
        if (!gatewayFactory.isMock()) {
            throw new BizException(ErrorCode.PAYMENT_MOCK_DISABLED,
                    "当前环境已关闭模拟支付，请使用微信 JSAPI 完成支付");
        }
        TenantOrder order = requireMemberOrder(orderId, memberId);
        if ("PAID".equals(order.getStatus())) {
            return order;
        }
        if ("PENDING".equals(order.getStatus())) {
            orderMapper.update(null, Wrappers.<TenantOrder>lambdaUpdate()
                    .eq(TenantOrder::getId, orderId).eq(TenantOrder::getStatus, "PENDING")
                    .set(TenantOrder::getStatus, "PAYING").set(TenantOrder::getPayChannel, "WECHAT_MOCK"));
        }
        return orderService.markPaid(orderId, "WECHAT_MOCK", "MOCK" + System.currentTimeMillis());
    }

    /**
     * 支付渠道异步回调。按 (tenant, channel, tradeNo) 幂等；重复通知直接返回成功。
     */
    @Transactional
    public Map<String, Object> handleNotify(String tenantCode, String channel,
                                            String rawBody, Map<String, String> headers) {
        PlatformTenant tenant = platformTenantMapper.selectOne(Wrappers.<PlatformTenant>lambdaQuery()
                .eq(PlatformTenant::getTenantCode, tenantCode));
        if (tenant == null) {
            throw new BizException(ErrorCode.TENANT_CODE_ERROR);
        }
        TenantContext.set(tenant.getId());
        try {
            PaymentGateway gateway = gatewayFactory.get(channel);
            PaymentGateway.NotifyPayload payload = gateway.parseNotify(rawBody, headers);
            Long duplicated = notifyMapper.selectCount(Wrappers.<TenantPaymentNotify>lambdaQuery()
                    .eq(TenantPaymentNotify::getChannel, channel)
                    .eq(TenantPaymentNotify::getTradeNo, payload.tradeNo()));
            if (duplicated > 0) {
                return Map.of("code", "SUCCESS", "message", "重复通知已忽略");
            }
            TenantOrder order = orderMapper.selectOne(Wrappers.<TenantOrder>lambdaQuery()
                    .eq(TenantOrder::getOrderNo, payload.outTradeNo()).last("limit 1"));
            if (order == null) {
                throw new BizException(ErrorCode.ORDER_NOT_FOUND, "回调订单不存在");
            }
            if (payload.amount() != null && payload.amount().compareTo(BigDecimal.ZERO) > 0
                    && payload.amount().compareTo(order.getPayAmount()) != 0) {
                insertNotify(tenant.getId(), channel, payload, "FAILED");
                throw new BizException(ErrorCode.PAYMENT_AMOUNT_MISMATCH);
            }
            insertNotify(tenant.getId(), channel, payload, "SUCCESS");
            if ("SUCCESS".equalsIgnoreCase(payload.status())) {
                orderService.markPaid(order.getId(), channel, payload.tradeNo());
                writePayLog(order, channel, "NOTIFY_SUCCESS", payload.amount());
            }
            return Map.of("code", "SUCCESS", "message", "OK");
        } finally {
            TenantContext.clear();
        }
    }

    private void insertNotify(Long tenantId, String channel, PaymentGateway.NotifyPayload payload, String status) {
        TenantPaymentNotify notify = new TenantPaymentNotify();
        notify.setTenantId(tenantId);
        notify.setChannel(channel);
        notify.setOutTradeNo(payload.outTradeNo());
        notify.setTradeNo(payload.tradeNo());
        notify.setAmount(payload.amount());
        notify.setStatus(status);
        notify.setRawJson(payload.raw());
        notify.setProcessedAt(LocalDateTime.now());
        try {
            notifyMapper.insert(notify);
        } catch (DuplicateKeyException e) {
            log.info("支付回调重复：{} {}", channel, payload.tradeNo());
        }
    }

    private TenantOrder requireMemberOrder(Long orderId, Long memberId) {
        TenantOrder order = orderMapper.selectById(orderId);
        if (order == null || !order.getMemberId().equals(memberId)) {
            throw new BizException(ErrorCode.ORDER_NOT_FOUND);
        }
        return order;
    }

    private void writePayLog(TenantOrder order, String channel, String status, BigDecimal amount) {
        TenantPayLog log = new TenantPayLog();
        log.setTenantId(order.getTenantId());
        log.setOrderId(order.getId());
        log.setChannel(channel == null ? "MOCK" : channel);
        log.setTradeNo("T" + System.currentTimeMillis());
        log.setAmount(amount == null ? order.getPayAmount() : amount);
        log.setStatus(status);
        payLogMapper.insert(log);
    }
}
