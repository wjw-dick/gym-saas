package com.gymsaas.tenant.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gymsaas.common.api.BizException;
import com.gymsaas.common.api.ErrorCode;
import com.gymsaas.common.api.PageResult;
import com.gymsaas.common.security.AuthContext;
import com.gymsaas.common.tenant.TenantContext;
import com.gymsaas.common.util.CryptoUtil;
import com.gymsaas.tenant.entity.*;
import com.gymsaas.tenant.mapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MemberCardService {

    private final TenantMemberMapper memberMapper;
    private final TenantCardTypeMapper cardTypeMapper;
    private final TenantMemberCardMapper memberCardMapper;
    private final TenantCardFlowMapper cardFlowMapper;
    private final TenantOrderMapper orderMapper;
    private final TenantBodyTestMapper bodyTestMapper;
    private final CryptoUtil cryptoUtil;

    // ---------------- 会员 ----------------
    public PageResult<TenantMember> memberPage(int page, int size, String keyword, Long storeId) {
        Long scope = AuthContext.scopedStoreId();
        Long finalStore = scope != null ? scope : storeId;
        LambdaQueryWrapper<TenantMember> wrapper = Wrappers.<TenantMember>lambdaQuery()
                .eq(finalStore != null, TenantMember::getStoreId, finalStore)
                .orderByDesc(TenantMember::getId);
        if (keyword != null && !keyword.isBlank()) {
            String hash = cryptoUtil.sha256(keyword);
            wrapper.and(w -> w.like(TenantMember::getName, keyword)
                    .or().like(TenantMember::getMemberNo, keyword)
                    .or().eq(TenantMember::getPhoneHash, hash));
        }
        return PageResult.of(memberMapper.selectPage(new Page<>(page, size), wrapper));
    }

    public Map<String, Object> memberDetail(Long id) {
        TenantMember member = memberMapper.selectById(id);
        if (member == null) {
            throw new BizException(ErrorCode.MEMBER_NOT_FOUND);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("member", member);
        result.put("cards", memberCards(id));
        result.put("recentFlows", cardFlowMapper.selectList(Wrappers.<TenantCardFlow>lambdaQuery()
                .eq(TenantCardFlow::getMemberId, id).orderByDesc(TenantCardFlow::getId).last("limit 10")));
        result.put("bodyTests", bodyTests(id));
        return result;
    }

    @Transactional
    public TenantMember saveMember(TenantMember member, String plainPhone) {
        if (member.getId() == null) {
            member.setTenantId(TenantContext.require());
            member.setMemberNo("M" + System.currentTimeMillis() + ThreadLocalRandom.current().nextInt(100, 999));
            member.setStatus(member.getStatus() == null ? "ACTIVE" : member.getStatus());
            member.setSource(member.getSource() == null ? "OFFLINE" : member.getSource());
            if (plainPhone != null && !plainPhone.isBlank()) {
                fillPhone(member, plainPhone);
            }
            memberMapper.insert(member);
        } else {
            if (plainPhone != null && !plainPhone.isBlank()) {
                fillPhone(member, plainPhone);
            }
            memberMapper.updateById(member);
        }
        return member;
    }

    private void fillPhone(TenantMember member, String plainPhone) {
        member.setPhone(cryptoUtil.encrypt(plainPhone));
        member.setPhoneHash(cryptoUtil.sha256(plainPhone));
        member.setPhoneMask(cryptoUtil.maskPhone(plainPhone));
    }

    public void deleteMember(Long id) {
        memberMapper.deleteById(id);
    }

    // ---------------- 卡种与卡 ----------------
    public List<TenantCardType> cardTypes() {
        return cardTypeMapper.selectList(Wrappers.<TenantCardType>lambdaQuery()
                .orderByAsc(TenantCardType::getSort).orderByDesc(TenantCardType::getId));
    }

    public TenantCardType saveCardType(TenantCardType cardType) {
        if (cardType.getId() == null) {
            cardType.setTenantId(TenantContext.require());
            cardType.setStatus(cardType.getStatus() == null ? "ENABLED" : cardType.getStatus());
            cardTypeMapper.insert(cardType);
        } else {
            cardTypeMapper.updateById(cardType);
        }
        return cardType;
    }

    public List<TenantMemberCard> memberCards(Long memberId) {
        return memberCardMapper.selectList(Wrappers.<TenantMemberCard>lambdaQuery()
                .eq(TenantMemberCard::getMemberId, memberId)
                .orderByDesc(TenantMemberCard::getId));
    }

    public PageResult<TenantCardFlow> cardFlows(int page, int size, Long memberId, Long cardId) {
        return PageResult.of(cardFlowMapper.selectPage(new Page<>(page, size),
                Wrappers.<TenantCardFlow>lambdaQuery()
                        .eq(memberId != null, TenantCardFlow::getMemberId, memberId)
                        .eq(cardId != null, TenantCardFlow::getCardId, cardId)
                        .orderByDesc(TenantCardFlow::getId)));
    }

    @Transactional
    public TenantMemberCard issueCardByStaff(Long memberId, Long cardTypeId, String payChannel) {
        TenantMember member = memberMapper.selectById(memberId);
        if (member == null) {
            throw new BizException(ErrorCode.MEMBER_NOT_FOUND);
        }
        TenantCardType cardType = cardTypeMapper.selectById(cardTypeId);
        if (cardType == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "卡种不存在");
        }
        TenantOrder order = new TenantOrder();
        order.setTenantId(TenantContext.require());
        order.setOrderNo(nextNo("O"));
        order.setMemberId(memberId);
        order.setStoreId(member.getStoreId());
        order.setBizType("CARD");
        order.setBizId(cardType.getId());
        order.setTitle(cardType.getName());
        order.setTotalAmount(cardType.getPrice());
        order.setDiscountAmount(BigDecimal.ZERO);
        order.setPayAmount(cardType.getPrice());
        order.setStatus("PAID");
        order.setPayChannel(payChannel == null ? "OFFLINE" : payChannel);
        order.setPaidAt(LocalDateTime.now());
        orderMapper.insert(order);
        return issueCardForOrder(order, cardType);
    }

    @Transactional
    public TenantMemberCard issueCardForOrder(TenantOrder order, TenantCardType cardType) {
        TenantMemberCard card = new TenantMemberCard();
        card.setTenantId(order.getTenantId());
        card.setMemberId(order.getMemberId());
        card.setCardTypeId(cardType.getId());
        card.setCardNo(nextNo("C"));
        card.setCardType(cardType.getCardType());
        card.setBalance(cardType.getInitAmount() == null ? BigDecimal.ZERO : cardType.getInitAmount());
        card.setRemainTimes(cardType.getTotalTimes() == null ? 0 : cardType.getTotalTimes());
        card.setTotalTimes(cardType.getTotalTimes() == null ? 0 : cardType.getTotalTimes());
        card.setRemainLessons(cardType.getLessonCount() == null ? 0 : cardType.getLessonCount());
        card.setTotalLessons(cardType.getLessonCount() == null ? 0 : cardType.getLessonCount());
        card.setStartDate(LocalDate.now());
        card.setExpireDate(LocalDate.now().plusDays(cardType.getValidDays() == null ? 365 : cardType.getValidDays()));
        card.setStatus("ACTIVE");
        card.setFrozenDays(0);
        memberCardMapper.insert(card);
        writeFlow(card, "ISSUE", order.getOrderNo(), card.getBalance(), card.getRemainTimes(),
                card.getRemainLessons(), "开卡");
        return card;
    }

    @Transactional
    public TenantMemberCard addLessonsForOrder(TenantOrder order, int lessons) {
        TenantMemberCard card = memberCardMapper.selectOne(Wrappers.<TenantMemberCard>lambdaQuery()
                .eq(TenantMemberCard::getMemberId, order.getMemberId())
                .eq(TenantMemberCard::getCardType, "PT")
                .eq(TenantMemberCard::getStatus, "ACTIVE")
                .orderByAsc(TenantMemberCard::getExpireDate).last("limit 1"));
        if (card == null) {
            TenantCardType cardType = cardTypeMapper.selectById(order.getBizId());
            if (cardType == null) {
                throw new BizException(ErrorCode.NOT_FOUND, "课时包卡种不存在");
            }
            return issueCardForOrder(order, cardType);
        }
        card.setRemainLessons(card.getRemainLessons() + lessons);
        card.setTotalLessons(card.getTotalLessons() + lessons);
        memberCardMapper.updateById(card);
        writeFlow(card, "PT_RECHARGE", order.getOrderNo(), BigDecimal.ZERO, 0, lessons, "购买私教课时");
        return card;
    }

    @Transactional
    public TenantMemberCard recharge(Long cardId, BigDecimal amount, String payChannel) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "充值金额必须大于 0");
        }
        TenantMemberCard card = memberCardMapper.selectById(cardId);
        if (card == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "会员卡不存在");
        }
        if (!"CASH".equals(card.getCardType())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "仅储值卡支持充值");
        }
        card.setBalance(card.getBalance().add(amount));
        memberCardMapper.updateById(card);

        TenantOrder order = new TenantOrder();
        order.setTenantId(card.getTenantId());
        order.setOrderNo(nextNo("O"));
        order.setMemberId(card.getMemberId());
        order.setBizType("RECHARGE");
        order.setBizId(card.getId());
        order.setTitle("储值卡充值");
        order.setTotalAmount(amount);
        order.setDiscountAmount(BigDecimal.ZERO);
        order.setPayAmount(amount);
        order.setStatus("PAID");
        order.setPayChannel(payChannel == null ? "OFFLINE" : payChannel);
        order.setPaidAt(LocalDateTime.now());
        orderMapper.insert(order);

        writeFlow(card, "RECHARGE", order.getOrderNo(), amount, 0, 0, "储值卡充值");
        return card;
    }

    @Transactional
    public TenantMemberCard freeze(Long cardId, int days, String reason) {
        TenantMemberCard card = memberCardMapper.selectById(cardId);
        if (card == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "会员卡不存在");
        }
        if (!"ACTIVE".equals(card.getStatus())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "当前卡状态不允许冻结");
        }
        card.setStatus("FROZEN");
        card.setFrozenDays((card.getFrozenDays() == null ? 0 : card.getFrozenDays()) + days);
        memberCardMapper.updateById(card);
        writeFlow(card, "FREEZE", null, BigDecimal.ZERO, 0, 0, reason == null ? "会员卡冻结" : reason);
        return card;
    }

    @Transactional
    public TenantMemberCard unfreeze(Long cardId) {
        TenantMemberCard card = memberCardMapper.selectById(cardId);
        if (card == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "会员卡不存在");
        }
        if (!"FROZEN".equals(card.getStatus())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "当前卡未冻结");
        }
        int days = card.getFrozenDays() == null ? 0 : card.getFrozenDays();
        card.setStatus("ACTIVE");
        card.setExpireDate(card.getExpireDate().plusDays(days));
        card.setFrozenDays(0);
        memberCardMapper.updateById(card);
        writeFlow(card, "UNFREEZE", null, BigDecimal.ZERO, 0, 0, "会员卡解冻，有效期顺延 " + days + " 天");
        return card;
    }

    /**
     * 自动选卡：权益匹配优先 → 到期最近优先 → 余额/次数最小优先
     */
    public TenantMemberCard selectCard(Long memberId, String courseType) {
        List<TenantMemberCard> cards = memberCardMapper.selectList(Wrappers.<TenantMemberCard>lambdaQuery()
                .eq(TenantMemberCard::getMemberId, memberId)
                .eq(TenantMemberCard::getStatus, "ACTIVE")
                .ge(TenantMemberCard::getExpireDate, LocalDate.now())
                .orderByAsc(TenantMemberCard::getExpireDate)
                .orderByAsc(TenantMemberCard::getRemainTimes)
                .orderByAsc(TenantMemberCard::getId));
        String reason = null;
        for (TenantMemberCard card : cards) {
            if ("PT".equals(courseType)) {
                if ("PT".equals(card.getCardType()) && card.getRemainLessons() > 0) {
                    return card;
                }
                reason = "私教课时不足";
                continue;
            }
            if ("TIMES".equals(card.getCardType()) && card.getRemainTimes() > 0) {
                return card;
            }
            if ("PERIOD".equals(card.getCardType())) {
                return card;
            }
            if (reason == null) {
                reason = "当前会员卡权益不含该课程";
            }
        }
        throw new BizException(ErrorCode.CARD_NOT_AVAILABLE,
                reason == null ? "没有可用的会员卡，请先开卡" : reason + "，请续卡或升级");
    }

    @Transactional
    public TenantMemberCard consumeForBooking(Long memberId, String courseType, String bizNo) {
        TenantMemberCard card = selectCard(memberId, courseType);
        if ("PT".equals(courseType)) {
            if (card.getRemainLessons() <= 0) {
                throw new BizException(ErrorCode.CARD_NO_LESSONS, "私教课时不足，请续购课时包");
            }
            card.setRemainLessons(card.getRemainLessons() - 1);
            memberCardMapper.updateById(card);
            writeFlow(card, "CONSUME_LESSON", bizNo, BigDecimal.ZERO, 0, -1, "私教课消耗");
        } else if ("TIMES".equals(card.getCardType())) {
            if (card.getRemainTimes() <= 0) {
                throw new BizException(ErrorCode.CARD_NO_TIMES, "会员卡次数不足，请续卡");
            }
            card.setRemainTimes(card.getRemainTimes() - 1);
            memberCardMapper.updateById(card);
            writeFlow(card, "CONSUME_TIMES", bizNo, BigDecimal.ZERO, -1, 0, "团课消耗");
        } else {
            writeFlow(card, "CONSUME_PERIOD", bizNo, BigDecimal.ZERO, 0, 0, "期限卡核销");
        }
        return card;
    }

    private void writeFlow(TenantMemberCard card, String bizType, String bizNo, BigDecimal amount,
                           int times, int lessons, String remark) {
        TenantCardFlow flow = new TenantCardFlow();
        flow.setTenantId(card.getTenantId());
        flow.setCardId(card.getId());
        flow.setMemberId(card.getMemberId());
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

    // ---------------- 体测 ----------------
    public List<TenantBodyTest> bodyTests(Long memberId) {
        return bodyTestMapper.selectList(Wrappers.<TenantBodyTest>lambdaQuery()
                .eq(TenantBodyTest::getMemberId, memberId).orderByDesc(TenantBodyTest::getTestDate));
    }

    public TenantBodyTest saveBodyTest(TenantBodyTest bodyTest) {
        bodyTest.setTenantId(TenantContext.require());
        bodyTestMapper.insert(bodyTest);
        return bodyTest;
    }

    public Map<String, Object> expiringCards(int days) {
        LocalDate target = LocalDate.now().plusDays(days);
        List<TenantMemberCard> cards = memberCardMapper.selectList(Wrappers.<TenantMemberCard>lambdaQuery()
                .eq(TenantMemberCard::getStatus, "ACTIVE")
                .le(TenantMemberCard::getExpireDate, target)
                .ge(TenantMemberCard::getExpireDate, LocalDate.now()));
        List<Map<String, Object>> rows = cards.stream().map(card -> {
            TenantMember member = memberMapper.selectById(card.getMemberId());
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("cardId", card.getId());
            row.put("cardNo", card.getCardNo());
            row.put("expireDate", card.getExpireDate());
            row.put("memberName", member == null ? null : member.getName());
            row.put("phoneMask", member == null ? null : member.getPhoneMask());
            return row;
        }).collect(Collectors.toList());
        return Map.of("total", rows.size(), "records", rows);
    }

    private String nextNo(String prefix) {
        return prefix + System.currentTimeMillis() + String.format("%03d", ThreadLocalRandom.current().nextInt(1000));
    }
}
