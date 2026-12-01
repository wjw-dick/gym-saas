package com.gymsaas.app.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.gymsaas.common.api.BizException;
import com.gymsaas.common.api.ErrorCode;
import com.gymsaas.common.security.AuthContext;
import com.gymsaas.common.security.AuthPrincipal;
import com.gymsaas.common.security.JwtService;
import com.gymsaas.common.tenant.TenantContext;
import com.gymsaas.common.util.CryptoUtil;
import com.gymsaas.platform.entity.PlatformTenant;
import com.gymsaas.platform.mapper.PlatformTenantMapper;
import com.gymsaas.tenant.entity.*;
import com.gymsaas.tenant.mapper.*;
import com.gymsaas.tenant.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AppService {

    private final PlatformTenantMapper platformTenantMapper;
    private final TenantMemberMapper memberMapper;
    private final TenantBookingMapper bookingMapper;
    private final TenantStoreMapper storeMapper;
    private final TenantMemberCardMapper memberCardMapper;
    private final TenantCardFlowMapper cardFlowMapper;
    private final TenantOrderMapper orderMapper;
    private final TenantMessageMapper messageMapper;
    private final TenantBodyTestMapper bodyTestMapper;
    private final TenantCoachMapper coachMapper;
    private final TenantCardTypeMapper cardTypeMapper;
    private final TenantEvaluationMapper evaluationMapper;
    private final TenantMemberCouponMapper memberCouponMapper;
    private final MemberCardService memberCardService;
    private final BookingService bookingService;
    private final OrderService orderService;
    private final com.gymsaas.payment.service.PaymentService paymentService;
    private final VenueService venueService;
    private final MarketingService marketingService;
    private final CmsService cmsService;
    private final CryptoUtil cryptoUtil;
    private final JwtService jwtService;

    public Map<String, Object> login(String tenantCode, String phone, String code, String name) {
        if (!"123456".equals(code)) {
            throw new BizException(ErrorCode.PARAM_ERROR, "验证码不正确（演示环境固定为 123456）");
        }
        PlatformTenant tenant = platformTenantMapper.selectOne(Wrappers.<PlatformTenant>lambdaQuery()
                .eq(PlatformTenant::getTenantCode, tenantCode));
        if (tenant == null) {
            throw new BizException(ErrorCode.TENANT_CODE_ERROR);
        }
        TenantAuthService.checkTenantUsable(tenant);
        TenantMember member;
        try {
            TenantContext.set(tenant.getId());
            String phoneHash = cryptoUtil.sha256(phone);
            member = memberMapper.selectOne(Wrappers.<TenantMember>lambdaQuery()
                    .eq(TenantMember::getPhoneHash, phoneHash).last("limit 1"));
            if (member == null) {
                TenantStore store = storeMapper.selectOne(Wrappers.<TenantStore>lambdaQuery()
                        .eq(TenantStore::getStatus, "ENABLED").orderByAsc(TenantStore::getSort).last("limit 1"));
                member = new TenantMember();
                member.setTenantId(tenant.getId());
                member.setMemberNo("M" + System.currentTimeMillis()
                        + ThreadLocalRandom.current().nextInt(100, 999));
                member.setName(name == null || name.isBlank() ? "会员" + phone.substring(phone.length() - 4) : name);
                member.setPhone(cryptoUtil.encrypt(phone));
                member.setPhoneHash(phoneHash);
                member.setPhoneMask(cryptoUtil.maskPhone(phone));
                member.setSource("WECHAT");
                member.setStatus("ACTIVE");
                member.setStoreId(store == null ? null : store.getId());
                memberMapper.insert(member);
            }
            if (!"ACTIVE".equals(member.getStatus())) {
                throw new BizException(ErrorCode.MEMBER_NOT_FOUND, "会员状态异常，请联系门店");
            }
        } finally {
            TenantContext.clear();
        }
        AuthPrincipal principal = new AuthPrincipal(member.getId(), "MEMBER", tenant.getId(),
                tenant.getTenantCode(), member.getName(), "MEMBER", member.getStoreId());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("token", jwtService.createToken(principal));
        result.put("expiresIn", jwtService.getExpireSeconds());
        result.put("member", Map.of("id", member.getId(), "name", member.getName(),
                "memberNo", member.getMemberNo(), "phoneMask", member.getPhoneMask(),
                "tenantCode", tenant.getTenantCode(), "tenantName", tenant.getTenantName()));
        return result;
    }

    /**
     * 小程序登录。演示环境用 code 派生 mock openid；拿到真实 AppID 后替换为 code2session。
     */
    public Map<String, Object> wxLogin(String tenantCode, String code, String nickname, String avatar) {
        if (code == null || code.isBlank()) {
            throw new BizException(ErrorCode.PARAM_ERROR, "缺少微信登录 code");
        }
        PlatformTenant tenant = platformTenantMapper.selectOne(Wrappers.<PlatformTenant>lambdaQuery()
                .eq(PlatformTenant::getTenantCode, tenantCode));
        if (tenant == null) {
            throw new BizException(ErrorCode.TENANT_CODE_ERROR);
        }
        TenantAuthService.checkTenantUsable(tenant);
        String openid = "mock_" + cryptoUtil.sha256(code).substring(0, 24);
        TenantMember member;
        try {
            TenantContext.set(tenant.getId());
            member = memberMapper.selectOne(Wrappers.<TenantMember>lambdaQuery()
                    .eq(TenantMember::getOpenid, openid).last("limit 1"));
            if (member == null) {
                TenantStore store = storeMapper.selectOne(Wrappers.<TenantStore>lambdaQuery()
                        .eq(TenantStore::getStatus, "ENABLED").orderByAsc(TenantStore::getSort).last("limit 1"));
                member = new TenantMember();
                member.setTenantId(tenant.getId());
                member.setMemberNo("M" + System.currentTimeMillis()
                        + ThreadLocalRandom.current().nextInt(100, 999));
                member.setName(nickname == null || nickname.isBlank() ? "微信会员" : nickname);
                member.setAvatar(avatar);
                member.setOpenid(openid);
                member.setUnionid("union_" + openid);
                member.setSource("WECHAT");
                member.setStatus("ACTIVE");
                member.setStoreId(store == null ? null : store.getId());
                memberMapper.insert(member);
            }
            if (!"ACTIVE".equals(member.getStatus())) {
                throw new BizException(ErrorCode.MEMBER_NOT_FOUND, "会员状态异常，请联系门店");
            }
        } finally {
            TenantContext.clear();
        }
        AuthPrincipal principal = new AuthPrincipal(member.getId(), "MEMBER", tenant.getId(),
                tenant.getTenantCode(), member.getName(), "MEMBER", member.getStoreId());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("token", jwtService.createToken(principal));
        result.put("expiresIn", jwtService.getExpireSeconds());
        result.put("member", Map.of("id", member.getId(), "name", member.getName(),
                "memberNo", member.getMemberNo(), "phoneMask", member.getPhoneMask() == null ? "" : member.getPhoneMask(),
                "tenantCode", tenant.getTenantCode(), "tenantName", tenant.getTenantName()));
        return result;
    }

    public Map<String, Object> memberCheckin(String qrCode, Long storeId) {
        if (qrCode == null || qrCode.isBlank()) {
            throw new BizException(ErrorCode.PARAM_ERROR, "请扫码或输入签到码");
        }
        TenantBooking booking = bookingMapper.selectOne(Wrappers.<TenantBooking>lambdaQuery()
                .eq(TenantBooking::getQrCode, qrCode).last("limit 1"));
        if (booking == null || !Objects.equals(booking.getMemberId(), currentMemberId())) {
            throw new BizException(ErrorCode.BOOKING_NOT_FOUND);
        }
        return bookingService.checkin(qrCode, booking.getId(), storeId);
    }

    public Map<String, Object> home() {        Long memberId = currentMemberId();
        TenantMember member = memberMapper.selectById(memberId);
        List<TenantMemberCard> cards = memberCardService.memberCards(memberId);
        List<TenantMessage> messages = messageMapper.selectList(Wrappers.<TenantMessage>lambdaQuery()
                .eq(TenantMessage::getMemberId, memberId).eq(TenantMessage::getReadFlag, 0)
                .orderByDesc(TenantMessage::getId).last("limit 5"));
        var banners = cmsService.banners();
        List<Map<String, Object>> todaySchedules = bookingService.scheduleListForApp(LocalDate.now(),
                member == null ? null : member.getStoreId());
        List<TenantStore> stores = storeMapper.selectList(Wrappers.<TenantStore>lambdaQuery()
                .eq(TenantStore::getStatus, "ENABLED").orderByAsc(TenantStore::getSort));
        PlatformTenant tenant = platformTenantMapper.selectById(TenantContext.require());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("tenantName", tenant == null ? "" : tenant.getTenantName());
        result.put("member", member);
        result.put("stores", stores);
        result.put("banners", banners);
        result.put("todaySchedules", todaySchedules);
        result.put("cards", cards);
        result.put("cardCount", cards.size());
        result.put("unreadMessages", messages.size());
        result.put("availableCoupons", marketingService.availableCoupons().size());
        return result;
    }

    public Map<String, Object> schedules(LocalDate date, Long storeId) {
        return Map.of("list", bookingService.scheduleListForApp(date, storeId));
    }

    public Map<String, Object> book(Long scheduleId) {
        return bookingService.book(scheduleId, currentMemberId());
    }

    public Map<String, Object> cancel(Long bookingId, String reason) {
        TenantBooking booking = requireMyBooking(bookingId);
        return bookingService.cancel(booking.getId(), reason);
    }

    public List<Map<String, Object>> myBookings() {
        return bookingService.myBookings(currentMemberId());
    }

    public List<TenantMemberCard> myCards() {
        return memberCardService.memberCards(currentMemberId());
    }

    public List<TenantCardFlow> myCardFlows(Long cardId) {
        return cardFlowMapper.selectList(Wrappers.<TenantCardFlow>lambdaQuery()
                .eq(TenantCardFlow::getMemberId, currentMemberId())
                .eq(cardId != null, TenantCardFlow::getCardId, cardId)
                .orderByDesc(TenantCardFlow::getId).last("limit 100"));
    }

    public List<TenantCardType> cardTypes() {
        return cardTypeMapper.selectList(Wrappers.<TenantCardType>lambdaQuery()
                .eq(TenantCardType::getStatus, "ENABLED").orderByAsc(TenantCardType::getSort));
    }

    public List<TenantOrder> myOrders() {
        return orderMapper.selectList(Wrappers.<TenantOrder>lambdaQuery()
                .eq(TenantOrder::getMemberId, currentMemberId())
                .orderByDesc(TenantOrder::getId).last("limit 100"));
    }

    public TenantOrder createCardOrder(Long cardTypeId, String clientToken) {
        return orderService.createCardOrder(currentMemberId(), cardTypeId, clientToken);
    }

    public TenantOrder payOrder(Long orderId, String channel) {
        return paymentService.mockPay(orderId, currentMemberId());
    }

    public Map<String, Object> prepayOrder(Long orderId, String channel, String openid) {
        return paymentService.prepay(orderId, currentMemberId(), channel, openid);
    }

    public TenantOrder mockPayOrder(Long orderId) {
        return paymentService.mockPay(orderId, currentMemberId());
    }

    public TenantRefund refundOrder(Long orderId, BigDecimal amount, String reason) {
        TenantOrder order = orderMapper.selectById(orderId);
        if (order == null || !order.getMemberId().equals(currentMemberId())) {
            throw new BizException(ErrorCode.ORDER_NOT_FOUND);
        }
        BigDecimal refundAmount = amount == null ? order.getPayAmount() : amount;
        return orderService.applyRefund(orderId, refundAmount, reason);
    }

    public List<Map<String, Object>> myCoupons() {
        return marketingService.myCoupons(currentMemberId());
    }

    public Object receiveCoupon(Long couponId) {
        return marketingService.receive(currentMemberId(), couponId);
    }

    public List<TenantCoupon> availableCoupons() {
        return marketingService.availableCoupons();
    }

    public List<TenantMessage> messages() {
        return messageMapper.selectList(Wrappers.<TenantMessage>lambdaQuery()
                .eq(TenantMessage::getMemberId, currentMemberId())
                .orderByDesc(TenantMessage::getId).last("limit 100"));
    }

    public void readMessage(Long id) {
        TenantMessage message = messageMapper.selectById(id);
        if (message != null && Objects.equals(message.getMemberId(), currentMemberId())) {
            message.setReadFlag(1);
            messageMapper.updateById(message);
        }
    }

    public List<TenantBodyTest> bodyTests() {
        return memberCardService.bodyTests(currentMemberId());
    }

    public TenantEvaluation evaluate(Long scheduleId, Integer score, String content) {
        return bookingService.evaluate(currentMemberId(), scheduleId, score, content);
    }

    public List<TenantCoach> coaches() {
        return coachMapper.selectList(Wrappers.<TenantCoach>lambdaQuery()
                .eq(TenantCoach::getStatus, "ENABLED").orderByDesc(TenantCoach::getRating));
    }

    public TenantMember profile() {
        return memberMapper.selectById(currentMemberId());
    }

    @Transactional
    public TenantMember updateProfile(String name, String avatar, String emergencyContact, String emergencyPhone) {
        TenantMember member = memberMapper.selectById(currentMemberId());
        if (member == null) {
            throw new BizException(ErrorCode.MEMBER_NOT_FOUND);
        }
        if (name != null && !name.isBlank()) member.setName(name);
        if (avatar != null) member.setAvatar(avatar);
        if (emergencyContact != null) member.setEmergencyContact(emergencyContact);
        if (emergencyPhone != null) member.setEmergencyPhone(emergencyPhone);
        memberMapper.updateById(member);
        return member;
    }

    public List<Map<String, Object>> venues() {
        return venueService.venues().stream().map(v -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", v.getId());
            map.put("name", v.getName());
            map.put("storeId", v.getStoreId());
            map.put("venueType", v.getVenueType());
            map.put("peakPrice", v.getPeakPrice());
            map.put("offpeakPrice", v.getOffpeakPrice());
            map.put("openTime", v.getOpenTime());
            map.put("closeTime", v.getCloseTime());
            map.put("description", v.getDescription());
            return map;
        }).collect(Collectors.toList());
    }

    public List<Map<String, Object>> venueSlots(Long venueId, LocalDate date) {
        return venueService.slots(venueId, date);
    }

    public Map<String, Object> bookVenue(Long venueId, List<Long> slotIds) {
        return venueService.book(currentMemberId(), venueId, slotIds);
    }

    public List<TenantEvaluation> myEvaluations() {
        return evaluationMapper.selectList(Wrappers.<TenantEvaluation>lambdaQuery()
                .eq(TenantEvaluation::getMemberId, currentMemberId())
                .orderByDesc(TenantEvaluation::getId));
    }

    private Long currentMemberId() {
        AuthPrincipal principal = AuthContext.require();
        if (!principal.isMember()) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        return principal.id();
    }

    private TenantBooking requireMyBooking(Long bookingId) {
        TenantBooking booking = bookingMapper.selectById(bookingId);
        if (booking == null || !Objects.equals(booking.getMemberId(), currentMemberId())) {
            throw new BizException(ErrorCode.BOOKING_NOT_FOUND);
        }
        return booking;
    }
}
