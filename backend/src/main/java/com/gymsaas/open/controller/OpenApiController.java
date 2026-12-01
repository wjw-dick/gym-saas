package com.gymsaas.open.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.gymsaas.common.api.BizException;
import com.gymsaas.common.api.ErrorCode;
import com.gymsaas.common.api.R;
import com.gymsaas.common.tenant.TenantContext;
import com.gymsaas.common.util.CryptoUtil;
import com.gymsaas.tenant.entity.TenantAccessLog;
import com.gymsaas.tenant.entity.TenantMember;
import com.gymsaas.tenant.entity.TenantMemberCard;
import com.gymsaas.tenant.mapper.TenantAccessLogMapper;
import com.gymsaas.tenant.mapper.TenantMemberCardMapper;
import com.gymsaas.tenant.mapper.TenantMemberMapper;
import com.gymsaas.tenant.service.BookingService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/open/v1")
@RequiredArgsConstructor
public class OpenApiController {

    private final TenantMemberMapper memberMapper;
    private final TenantMemberCardMapper memberCardMapper;
    private final TenantAccessLogMapper accessLogMapper;
    private final BookingService bookingService;
    private final CryptoUtil cryptoUtil;

    public record CheckinReq(String qrCode, Long storeId) {
    }

    public record AccessReq(Long memberId, String memberNo, String phone, Long storeId,
                            String deviceNo, String direction) {
    }

    @GetMapping("/health")
    public R<Map<String, Object>> health() {
        return R.ok(Map.of("status", "UP", "tenantId", TenantContext.require()));
    }

    @GetMapping("/members")
    public R<Map<String, Object>> memberByPhone(@RequestParam String phone) {
        String hash = cryptoUtil.sha256(phone);
        TenantMember member = memberMapper.selectOne(Wrappers.<TenantMember>lambdaQuery()
                .eq(TenantMember::getPhoneHash, hash).last("limit 1"));
        if (member == null) {
            throw new BizException(ErrorCode.MEMBER_NOT_FOUND);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", member.getId());
        result.put("memberNo", member.getMemberNo());
        result.put("name", member.getName());
        result.put("phoneMask", member.getPhoneMask());
        result.put("status", member.getStatus());
        result.put("cards", memberCardMapper.selectList(Wrappers.<TenantMemberCard>lambdaQuery()
                .eq(TenantMemberCard::getMemberId, member.getId())));
        return R.ok(result);
    }

    @GetMapping("/cards")
    public R<List<TenantMemberCard>> cards(@RequestParam Long memberId) {
        return R.ok(memberCardMapper.selectList(Wrappers.<TenantMemberCard>lambdaQuery()
                .eq(TenantMemberCard::getMemberId, memberId)));
    }

    @GetMapping("/schedules")
    public R<Map<String, Object>> schedules(
            @RequestParam(required = false) Long storeId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return R.ok(Map.of("list", bookingService.scheduleListForApp(date, storeId)));
    }

    @PostMapping("/checkin")
    public R<Map<String, Object>> checkin(@RequestBody CheckinReq req) {
        return R.ok(bookingService.checkin(req.qrCode(), null, req.storeId()));
    }

    @PostMapping("/access/verify")
    public R<Map<String, Object>> accessVerify(@RequestBody AccessReq req) {
        TenantMember member = null;
        if (req.memberId() != null) {
            member = memberMapper.selectById(req.memberId());
        } else if (req.memberNo() != null && !req.memberNo().isBlank()) {
            member = memberMapper.selectOne(Wrappers.<TenantMember>lambdaQuery()
                    .eq(TenantMember::getMemberNo, req.memberNo()).last("limit 1"));
        } else if (req.phone() != null && !req.phone().isBlank()) {
            member = memberMapper.selectOne(Wrappers.<TenantMember>lambdaQuery()
                    .eq(TenantMember::getPhoneHash, cryptoUtil.sha256(req.phone())).last("limit 1"));
        }

        TenantMemberCard card = null;
        String reason;
        boolean allow = false;
        if (member == null) {
            reason = "会员不存在";
        } else if (!"ACTIVE".equals(member.getStatus())) {
            reason = "会员状态不可通行";
        } else {
            card = memberCardMapper.selectOne(Wrappers.<TenantMemberCard>lambdaQuery()
                    .eq(TenantMemberCard::getMemberId, member.getId())
                    .eq(TenantMemberCard::getStatus, "ACTIVE")
                    .ge(TenantMemberCard::getExpireDate, LocalDate.now())
                    .orderByAsc(TenantMemberCard::getExpireDate).last("limit 1"));
            if (card == null) {
                reason = "无有效会员卡";
            } else {
                allow = true;
                reason = "通行正常";
            }
        }

        TenantAccessLog log = new TenantAccessLog();
        log.setTenantId(TenantContext.require());
        log.setMemberId(member == null ? null : member.getId());
        log.setCardId(card == null ? null : card.getId());
        log.setStoreId(req.storeId());
        log.setDeviceNo(req.deviceNo());
        log.setDirection(req.direction() == null ? "IN" : req.direction());
        log.setResult(allow ? "ALLOW" : "DENY");
        log.setReason(reason);
        accessLogMapper.insert(log);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("allow", allow);
        result.put("result", allow ? "ALLOW" : "DENY");
        result.put("reason", reason);
        result.put("logId", log.getId());
        if (member != null) {
            result.put("memberId", member.getId());
            result.put("memberNo", member.getMemberNo());
            result.put("memberName", member.getName());
        }
        if (card != null) {
            result.put("cardId", card.getId());
            result.put("cardNo", card.getCardNo());
        }
        return R.ok(result);
    }
}
