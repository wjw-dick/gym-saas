package com.gymsaas.tenant.service;

import com.gymsaas.common.api.BizException;
import com.gymsaas.common.api.ErrorCode;
import com.gymsaas.common.security.AuthContext;
import com.gymsaas.common.tenant.TenantContext;
import com.gymsaas.tenant.entity.TenantCardFlow;
import com.gymsaas.tenant.entity.TenantCardType;
import com.gymsaas.tenant.entity.TenantMember;
import com.gymsaas.tenant.entity.TenantMemberCard;
import com.gymsaas.tenant.entity.TenantOrder;
import com.gymsaas.tenant.entity.TenantRefund;
import com.gymsaas.tenant.mapper.TenantCardFlowMapper;
import com.gymsaas.tenant.mapper.TenantCardTypeMapper;
import com.gymsaas.tenant.mapper.TenantMemberCardMapper;
import com.gymsaas.tenant.mapper.TenantMemberMapper;
import com.gymsaas.tenant.mapper.TenantOrderMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class CardLifecycleService {

    private final TenantMemberCardMapper memberCardMapper;
    private final TenantCardTypeMapper cardTypeMapper;
    private final TenantMemberMapper memberMapper;
    private final TenantOrderMapper orderMapper;
    private final TenantCardFlowMapper cardFlowMapper;
    private final OrderService orderService;

    public Map<String, Object> quote(Long cardId) {
        TenantMemberCard card = requireCard(cardId);
        TenantCardType type = cardTypeMapper.selectById(card.getCardTypeId());
        BigDecimal suggested = settlementAmount(card, type);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("cardId", card.getId());
        result.put("cardNo", card.getCardNo());
        result.put("cardType", card.getCardType());
        result.put("cardTypeName", type == null ? "" : type.getName());
        result.put("balance", card.getBalance());
        result.put("remainTimes", card.getRemainTimes());
        result.put("remainLessons", card.getRemainLessons());
        result.put("expireDate", card.getExpireDate());
        result.put("suggestedAmount", suggested);
        return result;
    }

    @Transactional
    public TenantMemberCard renew(Long cardId, BigDecimal amount, String payChannel) {
        TenantMemberCard card = requireActiveCard(cardId);
        TenantCardType type = requireType(card.getCardTypeId());
        BigDecimal price = amount == null || amount.compareTo(BigDecimal.ZERO) <= 0
                ? type.getPrice() : amount;
        if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "续卡金额必须大于 0");
        }
        int validDays = type.getValidDays() == null ? 365 : type.getValidDays();
        LocalDate base = card.getExpireDate() != null && card.getExpireDate().isAfter(LocalDate.now())
                ? card.getExpireDate() : LocalDate.now();
        card.setExpireDate(base.plusDays(validDays));

        int addTimes = 0;
        int addLessons = 0;
        BigDecimal addBalance = BigDecimal.ZERO;
        if ("TIMES".equals(type.getCardType())) {
            addTimes = type.getTotalTimes() == null ? 0 : type.getTotalTimes();
            card.setRemainTimes((card.getRemainTimes() == null ? 0 : card.getRemainTimes()) + addTimes);
            card.setTotalTimes((card.getTotalTimes() == null ? 0 : card.getTotalTimes()) + addTimes);
        } else if ("PT".equals(type.getCardType())) {
            addLessons = type.getLessonCount() == null ? 0 : type.getLessonCount();
            card.setRemainLessons((card.getRemainLessons() == null ? 0 : card.getRemainLessons()) + addLessons);
            card.setTotalLessons((card.getTotalLessons() == null ? 0 : card.getTotalLessons()) + addLessons);
        } else if ("CASH".equals(type.getCardType())) {
            addBalance = type.getInitAmount() == null ? BigDecimal.ZERO : type.getInitAmount();
            card.setBalance((card.getBalance() == null ? BigDecimal.ZERO : card.getBalance()).add(addBalance));
        }
        memberCardMapper.updateById(card);

        TenantOrder order = paidOrder(card.getMemberId(), "RENEW", card.getId(),
                "续卡-" + type.getName(), price, payChannel);
        writeFlow(card, card.getMemberId(), "RENEW", order.getOrderNo(), addBalance, addTimes, addLessons,
                "续卡：" + type.getName() + "，有效期至 " + card.getExpireDate());
        return card;
    }

    @Transactional
    public Map<String, Object> upgrade(Long cardId, Long newCardTypeId, BigDecimal amount, String payChannel) {
        TenantMemberCard oldCard = requireActiveCard(cardId);
        if (newCardTypeId == null || newCardTypeId.equals(oldCard.getCardTypeId())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "请选择不同的目标卡种");
        }
        TenantCardType oldType = cardTypeMapper.selectById(oldCard.getCardTypeId());
        TenantCardType newType = requireType(newCardTypeId);
        BigDecimal defaultAmount = newType.getPrice()
                .subtract(oldType == null || oldType.getPrice() == null ? BigDecimal.ZERO : oldType.getPrice())
                .max(new BigDecimal("0.01"));
        BigDecimal price = amount == null || amount.compareTo(BigDecimal.ZERO) <= 0 ? defaultAmount : amount;

        TenantOrder order = paidOrder(oldCard.getMemberId(), "UPGRADE", oldCard.getId(),
                "升级-" + oldCard.getCardNo() + "→" + newType.getName(), price, payChannel);
        oldCard.setStatus("UPGRADED");
        memberCardMapper.updateById(oldCard);
        writeFlow(oldCard, oldCard.getMemberId(), "UPGRADE_OUT", order.getOrderNo(),
                BigDecimal.ZERO, 0, 0, "升级为 " + newType.getName());

        TenantMemberCard newCard = buildCard(oldCard.getMemberId(), newType, oldCard.getId());
        if ("CASH".equals(oldCard.getCardType()) && "CASH".equals(newCard.getCardType())) {
            BigDecimal carry = oldCard.getBalance() == null ? BigDecimal.ZERO : oldCard.getBalance();
            newCard.setBalance(newCard.getBalance().add(carry));
            memberCardMapper.updateById(newCard);
            oldCard.setBalance(BigDecimal.ZERO);
            memberCardMapper.updateById(oldCard);
            writeFlow(newCard, newCard.getMemberId(), "UPGRADE_IN", order.getOrderNo(),
                    carry, 0, 0, "承接原卡余额");
        } else {
            writeFlow(newCard, newCard.getMemberId(), "UPGRADE_IN", order.getOrderNo(),
                    newCard.getBalance(), newCard.getRemainTimes(), newCard.getRemainLessons(),
                    "升级开卡：" + newType.getName());
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("oldCard", oldCard);
        result.put("newCard", newCard);
        result.put("orderNo", order.getOrderNo());
        result.put("payAmount", order.getPayAmount());
        return result;
    }

    @Transactional
    public TenantMemberCard transfer(Long cardId, Long targetMemberId, String reason) {
        TenantMemberCard card = requireActiveCard(cardId);
        TenantMember target = memberMapper.selectById(targetMemberId);
        if (target == null) {
            throw new BizException(ErrorCode.MEMBER_NOT_FOUND);
        }
        Long oldMemberId = card.getMemberId();
        if (target.getId().equals(oldMemberId)) {
            throw new BizException(ErrorCode.PARAM_ERROR, "转卡对象不能是当前持卡人");
        }
        TenantMember oldMember = memberMapper.selectById(oldMemberId);
        card.setMemberId(target.getId());
        memberCardMapper.updateById(card);
        String remark = "转卡：" + (oldMember == null ? oldMemberId : oldMember.getName())
                + " → " + target.getName() + (reason == null || reason.isBlank() ? "" : "，" + reason);
        writeFlow(card, oldMemberId, "TRANSFER_OUT", null, BigDecimal.ZERO, 0, 0, remark);
        writeFlow(card, target.getId(), "TRANSFER_IN", null, BigDecimal.ZERO, 0, 0, remark);
        return card;
    }

    @Transactional
    public Map<String, Object> surrender(Long cardId, BigDecimal amount, String reason) {
        TenantMemberCard card = requireActiveCard(cardId);
        TenantCardType type = cardTypeMapper.selectById(card.getCardTypeId());
        BigDecimal suggested = settlementAmount(card, type);
        if (suggested.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "当前卡无可结算金额");
        }
        BigDecimal settlement = amount == null ? suggested : amount;
        if (settlement.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "退卡结算金额必须大于 0");
        }
        if (settlement.compareTo(suggested) > 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "退卡金额不能超过可结算金额 " + suggested);
        }
        TenantOrder order = paidOrder(card.getMemberId(), "CARD_RETURN", card.getId(),
                "退卡结算-" + card.getCardNo(), settlement, "OFFLINE");
        TenantRefund refund = orderService.applyRefund(order.getId(), settlement,
                reason == null || reason.isBlank() ? "会员退卡结算" : reason);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("cardId", card.getId());
        result.put("suggestedAmount", suggested);
        result.put("settlementAmount", settlement);
        result.put("orderId", order.getId());
        result.put("orderNo", order.getOrderNo());
        result.put("refundId", refund.getId());
        result.put("refundStatus", refund.getStatus());
        result.put("message", "PENDING".equals(refund.getStatus())
                ? "退卡金额超过自动审批阈值，已提交审批" : "退卡结算已完成");
        return result;
    }

    private BigDecimal settlementAmount(TenantMemberCard card, TenantCardType type) {
        if (card == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal price = type == null || type.getPrice() == null ? BigDecimal.ZERO : type.getPrice();
        BigDecimal amount = BigDecimal.ZERO;
        if ("CASH".equals(card.getCardType())) {
            amount = card.getBalance() == null ? BigDecimal.ZERO : card.getBalance();
        } else if ("TIMES".equals(card.getCardType())) {
            int total = card.getTotalTimes() == null || card.getTotalTimes() <= 0
                    ? (type == null || type.getTotalTimes() == null ? 1 : type.getTotalTimes())
                    : card.getTotalTimes();
            amount = price.multiply(BigDecimal.valueOf(card.getRemainTimes() == null ? 0 : card.getRemainTimes()))
                    .divide(BigDecimal.valueOf(Math.max(total, 1)), 2, RoundingMode.HALF_UP);
        } else if ("PT".equals(card.getCardType())) {
            int total = card.getTotalLessons() == null || card.getTotalLessons() <= 0
                    ? (type == null || type.getLessonCount() == null ? 1 : type.getLessonCount())
                    : card.getTotalLessons();
            amount = price.multiply(BigDecimal.valueOf(card.getRemainLessons() == null ? 0 : card.getRemainLessons()))
                    .divide(BigDecimal.valueOf(Math.max(total, 1)), 2, RoundingMode.HALF_UP);
        } else {
            int validDays = type == null || type.getValidDays() == null || type.getValidDays() <= 0
                    ? 365 : type.getValidDays();
            long remainDays = card.getExpireDate() == null ? 0
                    : Math.max(ChronoUnit.DAYS.between(LocalDate.now(), card.getExpireDate()), 0);
            amount = price.multiply(BigDecimal.valueOf(remainDays))
                    .divide(BigDecimal.valueOf(validDays), 2, RoundingMode.HALF_UP);
        }
        return amount.max(BigDecimal.ZERO).min(price.max(BigDecimal.ZERO).add(
                card.getBalance() == null ? BigDecimal.ZERO : card.getBalance()));
    }

    private TenantMemberCard buildCard(Long memberId, TenantCardType type, Long sourceCardId) {
        TenantMemberCard card = new TenantMemberCard();
        card.setTenantId(TenantContext.require());
        card.setMemberId(memberId);
        card.setCardTypeId(type.getId());
        card.setCardNo("C" + System.currentTimeMillis() + ThreadLocalRandom.current().nextInt(100, 999));
        card.setCardType(type.getCardType());
        card.setBalance(type.getInitAmount() == null ? BigDecimal.ZERO : type.getInitAmount());
        card.setRemainTimes(type.getTotalTimes() == null ? 0 : type.getTotalTimes());
        card.setTotalTimes(type.getTotalTimes() == null ? 0 : type.getTotalTimes());
        card.setRemainLessons(type.getLessonCount() == null ? 0 : type.getLessonCount());
        card.setTotalLessons(type.getLessonCount() == null ? 0 : type.getLessonCount());
        card.setStartDate(LocalDate.now());
        card.setExpireDate(LocalDate.now().plusDays(type.getValidDays() == null ? 365 : type.getValidDays()));
        card.setStatus("ACTIVE");
        card.setFrozenDays(0);
        card.setSourceCardId(sourceCardId);
        memberCardMapper.insert(card);
        return card;
    }

    private TenantOrder paidOrder(Long memberId, String bizType, Long bizId, String title,
                                  BigDecimal amount, String payChannel) {
        TenantMember member = memberMapper.selectById(memberId);
        TenantOrder order = new TenantOrder();
        order.setTenantId(TenantContext.require());
        order.setOrderNo("O" + System.currentTimeMillis() + ThreadLocalRandom.current().nextInt(100, 999));
        order.setMemberId(memberId);
        order.setStoreId(member == null ? null : member.getStoreId());
        order.setBizType(bizType);
        order.setBizId(bizId);
        order.setTitle(title);
        order.setTotalAmount(amount);
        order.setDiscountAmount(BigDecimal.ZERO);
        order.setPayAmount(amount);
        order.setStatus("PAID");
        order.setPayChannel(payChannel == null || payChannel.isBlank() ? "OFFLINE" : payChannel);
        order.setPaidAt(LocalDateTime.now());
        orderMapper.insert(order);
        return order;
    }

    private void writeFlow(TenantMemberCard card, Long memberId, String bizType, String bizNo,
                           BigDecimal amount, int times, int lessons, String remark) {
        TenantCardFlow flow = new TenantCardFlow();
        flow.setTenantId(card.getTenantId());
        flow.setCardId(card.getId());
        flow.setMemberId(memberId);
        flow.setBizType(bizType);
        flow.setBizNo(bizNo);
        flow.setChangeAmount(amount);
        flow.setChangeTimes(times);
        flow.setChangeLessons(lessons);
        flow.setAfterBalance(card.getBalance());
        flow.setAfterTimes(card.getRemainTimes());
        flow.setAfterLessons(card.getRemainLessons());
        flow.setOperatorId(AuthContext.get() == null ? null : AuthContext.accountId());
        flow.setOperatorName(AuthContext.get() == null ? "系统" : AuthContext.require().name());
        flow.setRemark(remark);
        cardFlowMapper.insert(flow);
    }

    private TenantMemberCard requireCard(Long id) {
        TenantMemberCard card = memberCardMapper.selectById(id);
        if (card == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "会员卡不存在");
        }
        return card;
    }

    private TenantMemberCard requireActiveCard(Long id) {
        TenantMemberCard card = requireCard(id);
        if (!"ACTIVE".equals(card.getStatus())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "当前卡状态不支持该操作");
        }
        return card;
    }

    private TenantCardType requireType(Long id) {
        TenantCardType type = cardTypeMapper.selectById(id);
        if (type == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "卡种不存在");
        }
        return type;
    }
}
