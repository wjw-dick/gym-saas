package com.gymsaas.tenant.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gymsaas.common.api.BizException;
import com.gymsaas.common.api.ErrorCode;
import com.gymsaas.common.api.PageResult;
import com.gymsaas.common.security.AuthContext;
import com.gymsaas.common.tenant.TenantContext;
import com.gymsaas.payment.gateway.PaymentGateway;
import com.gymsaas.payment.gateway.PaymentGatewayFactory;
import com.gymsaas.tenant.entity.*;
import com.gymsaas.tenant.mapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final TenantOrderMapper orderMapper;
    private final TenantRefundMapper refundMapper;
    private final TenantPayLogMapper payLogMapper;
    private final TenantMemberMapper memberMapper;
    private final TenantCardTypeMapper cardTypeMapper;
    private final TenantCouponMapper couponMapper;
    private final TenantMemberCouponMapper memberCouponMapper;
    private final TenantCardFlowMapper cardFlowMapper;
    private final TenantMemberCardMapper memberCardMapper;
    private final TenantVenueSlotMapper venueSlotMapper;
    private final MemberCardService memberCardService;
    private final TenantSystemService systemService;
    private final PaymentGatewayFactory paymentGatewayFactory;

    public PageResult<TenantOrder> page(int page, int size, String status, String bizType, String keyword) {
        return PageResult.of(orderMapper.selectPage(new Page<>(page, size),
                Wrappers.<TenantOrder>lambdaQuery()
                        .eq(status != null && !status.isBlank(), TenantOrder::getStatus, status)
                        .eq(bizType != null && !bizType.isBlank(), TenantOrder::getBizType, bizType)
                        .like(keyword != null && !keyword.isBlank(), TenantOrder::getOrderNo, keyword)
                        .orderByDesc(TenantOrder::getId)));
    }

    public TenantOrder get(Long id) {
        TenantOrder order = orderMapper.selectById(id);
        if (order == null) {
            throw new BizException(ErrorCode.ORDER_NOT_FOUND);
        }
        return order;
    }

    @Transactional
    public TenantOrder createCardOrder(Long memberId, Long cardTypeId, String clientToken) {
        TenantMember member = requireMember(memberId);
        TenantCardType cardType = cardTypeMapper.selectById(cardTypeId);
        if (cardType == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "卡种不存在");
        }
        String bizType = "PT".equals(cardType.getCardType()) ? "PT" : "CARD";
        return createOrder(member, bizType, cardType.getId(), cardType.getName(), cardType.getPrice(), clientToken, null);
    }

    @Transactional
    public TenantOrder createOrder(TenantMember member, String bizType, Long bizId, String title,
                                   BigDecimal totalAmount, String clientToken, Long couponId) {
        if (clientToken != null && !clientToken.isBlank()) {
            TenantOrder exists = orderMapper.selectOne(Wrappers.<TenantOrder>lambdaQuery()
                    .eq(TenantOrder::getClientToken, clientToken).last("limit 1"));
            if (exists != null) {
                return exists;
            }
        }
        BigDecimal discount = BigDecimal.ZERO;
        if (couponId != null) {
            TenantMemberCoupon memberCoupon = memberCouponMapper.selectOne(Wrappers.<TenantMemberCoupon>lambdaQuery()
                    .eq(TenantMemberCoupon::getMemberId, member.getId())
                    .eq(TenantMemberCoupon::getCouponId, couponId)
                    .eq(TenantMemberCoupon::getStatus, "UNUSED").last("limit 1"));
            if (memberCoupon == null) {
                throw new BizException(ErrorCode.PARAM_ERROR, "优惠券不可用");
            }
            TenantCoupon coupon = couponMapper.selectById(couponId);
            if (coupon == null || !"ENABLED".equals(coupon.getStatus())
                    || (coupon.getValidTo() != null && coupon.getValidTo().isBefore(LocalDate.now()))) {
                throw new BizException(ErrorCode.PARAM_ERROR, "优惠券已失效");
            }
            if ("FULL_REDUCE".equals(coupon.getCouponType())
                    && totalAmount.compareTo(coupon.getThresholdAmount()) >= 0) {
                discount = coupon.getDiscountAmount();
            } else if ("DISCOUNT".equals(coupon.getCouponType()) && coupon.getDiscountRate() != null) {
                discount = totalAmount.multiply(BigDecimal.ONE.subtract(coupon.getDiscountRate()))
                        .setScale(2, RoundingMode.HALF_UP);
            }
            if (discount.compareTo(totalAmount) >= 0) {
                discount = totalAmount.subtract(BigDecimal.valueOf(0.01));
            }
        }
        TenantOrder order = new TenantOrder();
        order.setTenantId(TenantContext.require());
        order.setOrderNo(nextNo("O"));
        order.setMemberId(member.getId());
        order.setStoreId(member.getStoreId());
        order.setBizType(bizType);
        order.setBizId(bizId);
        order.setTitle(title);
        order.setTotalAmount(totalAmount);
        order.setDiscountAmount(discount);
        order.setPayAmount(totalAmount.subtract(discount).max(BigDecimal.valueOf(0.01)));
        order.setCouponId(couponId);
        order.setStatus("PENDING");
        order.setClientToken(clientToken);
        orderMapper.insert(order);
        return order;
    }

    @Transactional
    public TenantOrder offlinePay(Long orderId, String channel) {
        return markPaid(orderId, channel == null ? "OFFLINE" : channel,
                "OFF" + System.currentTimeMillis());
    }

    @Transactional
    public TenantOrder markPaid(Long orderId, String channel, String tradeNo) {
        TenantOrder order = get(orderId);
        if ("PAID".equals(order.getStatus())) {
            return order;
        }
        if (!"PENDING".equals(order.getStatus()) && !"PAYING".equals(order.getStatus())) {
            throw new BizException(ErrorCode.ORDER_STATUS_ERROR, "订单状态不允许支付");
        }
        int updated = orderMapper.update(null, Wrappers.<TenantOrder>lambdaUpdate()
                .eq(TenantOrder::getId, orderId)
                .in(TenantOrder::getStatus, "PENDING", "PAYING")
                .set(TenantOrder::getStatus, "PAID")
                .set(TenantOrder::getPayChannel, channel == null ? "MOCK" : channel)
                .set(TenantOrder::getPayNo, tradeNo == null ? "MOCK" + System.currentTimeMillis() : tradeNo)
                .set(TenantOrder::getPaidAt, LocalDateTime.now()));
        if (updated == 0) {
            return get(orderId);
        }
        order = get(orderId);
        payLog(order, channel, "SUCCESS", null);
        handlePaid(order);
        return get(orderId);
    }

    private void handlePaid(TenantOrder order) {
        if (order.getCouponId() != null) {
            TenantMemberCoupon memberCoupon = memberCouponMapper.selectOne(Wrappers.<TenantMemberCoupon>lambdaQuery()
                    .eq(TenantMemberCoupon::getMemberId, order.getMemberId())
                    .eq(TenantMemberCoupon::getCouponId, order.getCouponId())
                    .eq(TenantMemberCoupon::getStatus, "UNUSED").last("limit 1"));
            if (memberCoupon != null) {
                memberCoupon.setStatus("USED");
                memberCoupon.setOrderId(order.getId());
                memberCoupon.setUsedAt(LocalDateTime.now());
                memberCouponMapper.updateById(memberCoupon);
                TenantCoupon coupon = couponMapper.selectById(order.getCouponId());
                if (coupon != null) {
                    coupon.setUsedCount(coupon.getUsedCount() + 1);
                    couponMapper.updateById(coupon);
                }
            }
        }
        switch (order.getBizType()) {
            case "CARD" -> {
                TenantCardType cardType = cardTypeMapper.selectById(order.getBizId());
                if (cardType != null) {
                    memberCardService.issueCardForOrder(order, cardType);
                }
            }
            case "PT" -> {
                TenantCardType cardType = cardTypeMapper.selectById(order.getBizId());
                int lessons = cardType == null || cardType.getLessonCount() == null ? 1 : cardType.getLessonCount();
                memberCardService.addLessonsForOrder(order, lessons);
            }
            case "VENUE" -> {
                List<TenantVenueSlot> slots = venueSlotMapper.selectList(Wrappers.<TenantVenueSlot>lambdaQuery()
                        .eq(TenantVenueSlot::getOrderId, order.getId()));
                for (TenantVenueSlot slot : slots) {
                    slot.setStatus("BOOKED");
                    slot.setHoldExpireAt(null);
                    venueSlotMapper.updateById(slot);
                }
            }
            default -> {
                // 商品等类型仅记账
            }
        }
    }

    @Transactional
    public TenantOrder close(Long orderId) {
        TenantOrder order = get(orderId);
        if (!"PENDING".equals(order.getStatus()) && !"PAYING".equals(order.getStatus())) {
            throw new BizException(ErrorCode.ORDER_STATUS_ERROR, "仅未支付订单可关闭");
        }
        order.setStatus("CLOSED");
        orderMapper.updateById(order);
        releaseCoupon(order);
        return order;
    }

    private void releaseCoupon(TenantOrder order) {
        if (order.getCouponId() == null) {
            return;
        }
        TenantMemberCoupon memberCoupon = memberCouponMapper.selectOne(Wrappers.<TenantMemberCoupon>lambdaQuery()
                .eq(TenantMemberCoupon::getMemberId, order.getMemberId())
                .eq(TenantMemberCoupon::getCouponId, order.getCouponId())
                .eq(TenantMemberCoupon::getStatus, "UNUSED").last("limit 1"));
        if (memberCoupon != null) {
            memberCoupon.setOrderId(null);
            memberCouponMapper.updateById(memberCoupon);
        }
    }

    @Transactional
    public TenantRefund applyRefund(Long orderId, BigDecimal amount, String reason) {
        TenantOrder order = get(orderId);
        if (!"PAID".equals(order.getStatus()) && !"PARTIAL_REFUND".equals(order.getStatus())) {
            throw new BizException(ErrorCode.ORDER_STATUS_ERROR, "订单当前状态不可退款");
        }
        BigDecimal refunded = refundMapper.selectList(Wrappers.<TenantRefund>lambdaQuery()
                        .eq(TenantRefund::getOrderId, orderId)
                        .in(TenantRefund::getStatus, "APPROVED", "SUCCESS"))
                .stream().map(TenantRefund::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "退款金额必须大于 0");
        }
        if (amount.add(refunded).compareTo(order.getPayAmount()) > 0) {
            throw new BizException(ErrorCode.REFUND_EXCEED);
        }
        TenantRefund refund = new TenantRefund();
        refund.setTenantId(TenantContext.require());
        refund.setRefundNo(nextNo("R"));
        refund.setOrderId(orderId);
        refund.setMemberId(order.getMemberId());
        refund.setAmount(amount);
        refund.setReason(reason);
        BigDecimal threshold = new BigDecimal(systemService.param("refundThreshold", "500"));
        if (amount.compareTo(threshold) <= 0) {
            refund.setStatus("PROCESSING");
            refund.setApproverId(AuthContext.get() == null ? null : AuthContext.accountId());
            refund.setApproverName(AuthContext.get() == null ? "系统自动审批" : AuthContext.require().name());
            refund.setApprovedAt(LocalDateTime.now());
            refundMapper.insert(refund);
            executeRefund(refund, order);
        } else {
            refund.setStatus("PENDING");
            refundMapper.insert(refund);
        }
        return refund;
    }

    @Transactional
    public TenantRefund approveRefund(Long refundId, boolean approved, String remark) {
        TenantRefund refund = refundMapper.selectById(refundId);
        if (refund == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "退款单不存在");
        }
        if (!"PENDING".equals(refund.getStatus())) {
            throw new BizException(ErrorCode.ORDER_STATUS_ERROR, "退款单已处理");
        }
        TenantOrder order = get(refund.getOrderId());
        if (approved) {
            refund.setStatus("PROCESSING");
            refund.setApproverId(AuthContext.accountId());
            refund.setApproverName(AuthContext.require().name());
            refund.setApprovedAt(LocalDateTime.now());
            refund.setRemark(remark);
            refundMapper.updateById(refund);
            executeRefund(refund, order);
        } else {
            refund.setStatus("REJECTED");
            refund.setApproverId(AuthContext.accountId());
            refund.setApproverName(AuthContext.require().name());
            refund.setApprovedAt(LocalDateTime.now());
            refund.setRemark(remark);
            refundMapper.updateById(refund);
        }
        return refund;
    }

    private void executeRefund(TenantRefund refund, TenantOrder order) {
        PaymentGateway gateway = paymentGatewayFactory.get(order.getPayChannel());
        PaymentGateway.RefundResult result;
        try {
            result = gateway.refund(new PaymentGateway.RefundCommand(
                    order.getTenantId(), order.getOrderNo(), refund.getRefundNo(),
                    refund.getAmount(), order.getPayAmount(), refund.getReason()));
        } catch (BizException e) {
            refund.setStatus("FAILED");
            refund.setFailReason(e.getMessage());
            refundMapper.updateById(refund);
            return;
        }
        refund.setChannelRefundNo(result.channelRefundNo());
        if (result.processing()) {
            refund.setStatus("PROCESSING");
            refundMapper.updateById(refund);
            return;
        }
        if (!result.success()) {
            refund.setStatus("FAILED");
            refund.setFailReason(result.message());
            refundMapper.updateById(refund);
            return;
        }
        refund.setStatus("SUCCESS");
        refundMapper.updateById(refund);

        BigDecimal refunded = refundMapper.selectList(Wrappers.<TenantRefund>lambdaQuery()
                        .eq(TenantRefund::getOrderId, order.getId())
                        .eq(TenantRefund::getStatus, "SUCCESS"))
                .stream().map(TenantRefund::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        String newStatus = refunded.compareTo(order.getPayAmount()) >= 0 ? "REFUNDED" : "PARTIAL_REFUND";
        order.setStatus(newStatus);
        orderMapper.updateById(order);
        payLog(order, order.getPayChannel(), "REFUND", refund.getAmount());
        reverseCardIfNeeded(order, refund.getAmount(), newStatus.equals("REFUNDED"));
    }

    private void reverseCardIfNeeded(TenantOrder order, BigDecimal amount, boolean full) {
        if ("CARD_RETURN".equals(order.getBizType())) {
            if (!full) {
                return;
            }
            TenantMemberCard card = memberCardMapper.selectById(order.getBizId());
            if (card == null) {
                return;
            }
            BigDecimal money = card.getBalance() == null ? BigDecimal.ZERO : card.getBalance();
            int times = card.getRemainTimes() == null ? 0 : card.getRemainTimes();
            int lessons = card.getRemainLessons() == null ? 0 : card.getRemainLessons();
            card.setBalance(BigDecimal.ZERO);
            card.setRemainTimes(0);
            card.setRemainLessons(0);
            card.setStatus("REFUNDED");
            memberCardMapper.updateById(card);

            TenantCardFlow flow = new TenantCardFlow();
            flow.setTenantId(card.getTenantId());
            flow.setCardId(card.getId());
            flow.setMemberId(card.getMemberId());
            flow.setBizType("CARD_RETURN");
            flow.setBizNo(order.getOrderNo());
            flow.setChangeAmount(money.negate());
            flow.setChangeTimes(-times);
            flow.setChangeLessons(-lessons);
            flow.setAfterBalance(BigDecimal.ZERO);
            flow.setAfterTimes(0);
            flow.setAfterLessons(0);
            flow.setOperatorName(AuthContext.get() == null ? "系统" : AuthContext.require().name());
            flow.setRemark("退卡结算清卡");
            cardFlowMapper.insert(flow);
            return;
        }
        if (!"CARD".equals(order.getBizType()) && !"PT".equals(order.getBizType())
                && !"RECHARGE".equals(order.getBizType())) {
            return;
        }
        TenantCardFlow issueFlow = cardFlowMapper.selectOne(Wrappers.<TenantCardFlow>lambdaQuery()
                .eq(TenantCardFlow::getBizNo, order.getOrderNo())
                .orderByAsc(TenantCardFlow::getId).last("limit 1"));
        if (issueFlow == null) {
            return;
        }
        TenantMemberCard card = memberCardMapper.selectById(issueFlow.getCardId());
        if (card == null) {
            return;
        }
        int times = full ? Math.min(card.getRemainTimes(), card.getTotalTimes()) : 0;
        int lessons = full ? Math.min(card.getRemainLessons(), card.getTotalLessons()) : 0;
        BigDecimal money = "RECHARGE".equals(order.getBizType()) || "CASH".equals(card.getCardType())
                ? amount.min(card.getBalance()) : BigDecimal.ZERO;
        card.setBalance(card.getBalance().subtract(money));
        card.setRemainTimes(card.getRemainTimes() - times);
        card.setRemainLessons(card.getRemainLessons() - lessons);
        if (full) {
            card.setStatus("REFUNDED");
        }
        memberCardMapper.updateById(card);

        TenantCardFlow flow = new TenantCardFlow();
        flow.setTenantId(card.getTenantId());
        flow.setCardId(card.getId());
        flow.setMemberId(card.getMemberId());
        flow.setBizType("REFUND");
        flow.setBizNo(order.getOrderNo());
        flow.setChangeAmount(money.negate());
        flow.setChangeTimes(-times);
        flow.setChangeLessons(-lessons);
        flow.setAfterBalance(card.getBalance());
        flow.setAfterTimes(card.getRemainTimes());
        flow.setAfterLessons(card.getRemainLessons());
        flow.setOperatorName(AuthContext.get() == null ? "系统" : AuthContext.require().name());
        flow.setRemark("订单退款回冲");
        cardFlowMapper.insert(flow);
    }

    public PageResult<TenantRefund> refundPage(int page, int size, String status) {
        return PageResult.of(refundMapper.selectPage(new Page<>(page, size),
                Wrappers.<TenantRefund>lambdaQuery()
                        .eq(status != null && !status.isBlank(), TenantRefund::getStatus, status)
                        .orderByDesc(TenantRefund::getId)));
    }

    private void payLog(TenantOrder order, String channel, String status, BigDecimal amount) {
        TenantPayLog log = new TenantPayLog();
        log.setTenantId(order.getTenantId());
        log.setOrderId(order.getId());
        log.setChannel(channel == null ? "MOCK" : channel);
        log.setTradeNo("MOCK" + System.currentTimeMillis());
        log.setAmount(amount == null ? order.getPayAmount() : amount);
        log.setStatus(status);
        payLogMapper.insert(log);
    }

    private TenantMember requireMember(Long memberId) {
        TenantMember member = memberMapper.selectById(memberId);
        if (member == null) {
            throw new BizException(ErrorCode.MEMBER_NOT_FOUND);
        }
        return member;
    }

    private String nextNo(String prefix) {
        return prefix + System.currentTimeMillis() + String.format("%03d", ThreadLocalRandom.current().nextInt(1000));
    }
}
