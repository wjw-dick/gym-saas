package com.gymsaas.tenant.controller;

import com.gymsaas.common.api.PageResult;
import com.gymsaas.common.api.R;
import com.gymsaas.common.audit.AuditLog;
import com.gymsaas.tenant.entity.*;
import com.gymsaas.tenant.service.CardLifecycleService;
import com.gymsaas.tenant.service.MemberCardService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/tenant")
@RequiredArgsConstructor
public class TenantMemberController {

    private final MemberCardService memberCardService;
    private final CardLifecycleService cardLifecycleService;

    public record MemberReq(TenantMember member, String phone) {
    }

    public record IssueCardReq(Long cardTypeId, String payChannel) {
    }

    public record RechargeReq(BigDecimal amount, String payChannel) {
    }

    public record FreezeReq(Integer days, String reason) {
    }

    public record RenewReq(BigDecimal amount, String payChannel) {
    }

    public record UpgradeReq(Long newCardTypeId, BigDecimal amount, String payChannel) {
    }

    public record TransferReq(Long targetMemberId, String reason) {
    }

    public record SurrenderReq(BigDecimal amount, String reason) {
    }

    // ---------------- 会员 ----------------
    @GetMapping("/members")
    public R<PageResult<TenantMember>> members(@RequestParam(defaultValue = "1") int page,
                                               @RequestParam(defaultValue = "20") int size,
                                               @RequestParam(required = false) String keyword,
                                               @RequestParam(required = false) Long storeId) {
        return R.ok(memberCardService.memberPage(page, size, keyword, storeId));
    }

    @GetMapping("/members/{id}")
    public R<Map<String, Object>> memberDetail(@PathVariable Long id) {
        return R.ok(memberCardService.memberDetail(id));
    }

    @PostMapping("/members")
    @AuditLog("新增会员")
    public R<TenantMember> createMember(@RequestBody MemberReq req) {
        return R.ok(memberCardService.saveMember(req.member(), req.phone()));
    }

    @PutMapping("/members/{id}")
    @AuditLog("编辑会员")
    public R<TenantMember> updateMember(@PathVariable Long id, @RequestBody MemberReq req) {
        req.member().setId(id);
        return R.ok(memberCardService.saveMember(req.member(), req.phone()));
    }

    @DeleteMapping("/members/{id}")
    @AuditLog("删除会员")
    public R<Void> deleteMember(@PathVariable Long id) {
        memberCardService.deleteMember(id);
        return R.ok();
    }

    @GetMapping("/members/{id}/cards")
    public R<List<TenantMemberCard>> memberCards(@PathVariable Long id) {
        return R.ok(memberCardService.memberCards(id));
    }

    @GetMapping("/members/{id}/body-tests")
    public R<List<TenantBodyTest>> bodyTests(@PathVariable Long id) {
        return R.ok(memberCardService.bodyTests(id));
    }

    @PostMapping("/members/{id}/body-tests")
    @AuditLog("录入体测")
    public R<TenantBodyTest> saveBodyTest(@PathVariable Long id, @RequestBody TenantBodyTest bodyTest) {
        bodyTest.setMemberId(id);
        return R.ok(memberCardService.saveBodyTest(bodyTest));
    }

    // ---------------- 卡种 ----------------
    @GetMapping("/card-types")
    public R<List<TenantCardType>> cardTypes() {
        return R.ok(memberCardService.cardTypes());
    }

    @PostMapping("/card-types")
    @AuditLog("新增卡种")
    public R<TenantCardType> createCardType(@RequestBody TenantCardType cardType) {
        return R.ok(memberCardService.saveCardType(cardType));
    }

    @PutMapping("/card-types/{id}")
    @AuditLog("编辑卡种")
    public R<TenantCardType> updateCardType(@PathVariable Long id, @RequestBody TenantCardType cardType) {
        cardType.setId(id);
        return R.ok(memberCardService.saveCardType(cardType));
    }

    // ---------------- 会员卡 ----------------
    @PostMapping("/members/{id}/cards")
    @AuditLog("会员开卡")
    public R<TenantMemberCard> issueCard(@PathVariable Long id, @RequestBody IssueCardReq req) {
        return R.ok(memberCardService.issueCardByStaff(id, req.cardTypeId(), req.payChannel()));
    }

    @PostMapping("/cards/{id}/recharge")
    @AuditLog("会员卡充值")
    public R<TenantMemberCard> recharge(@PathVariable Long id, @RequestBody RechargeReq req) {
        return R.ok(memberCardService.recharge(id, req.amount(), req.payChannel()));
    }

    @PostMapping("/cards/{id}/freeze")
    @AuditLog("冻结会员卡")
    public R<TenantMemberCard> freeze(@PathVariable Long id, @RequestBody FreezeReq req) {
        return R.ok(memberCardService.freeze(id, req.days() == null ? 0 : req.days(), req.reason()));
    }

    @PostMapping("/cards/{id}/unfreeze")
    @AuditLog("解冻会员卡")
    public R<TenantMemberCard> unfreeze(@PathVariable Long id) {
        return R.ok(memberCardService.unfreeze(id));
    }

    @GetMapping("/cards/{id}/surrender-quote")
    public R<Map<String, Object>> surrenderQuote(@PathVariable Long id) {
        return R.ok(cardLifecycleService.quote(id));
    }

    @PostMapping("/cards/{id}/renew")
    @AuditLog("会员卡续卡")
    public R<TenantMemberCard> renew(@PathVariable Long id, @RequestBody RenewReq req) {
        return R.ok(cardLifecycleService.renew(id, req.amount(), req.payChannel()));
    }

    @PostMapping("/cards/{id}/upgrade")
    @AuditLog("会员卡升级")
    public R<Map<String, Object>> upgrade(@PathVariable Long id, @RequestBody UpgradeReq req) {
        return R.ok(cardLifecycleService.upgrade(id, req.newCardTypeId(), req.amount(), req.payChannel()));
    }

    @PostMapping("/cards/{id}/transfer")
    @AuditLog("会员卡转卡")
    public R<TenantMemberCard> transfer(@PathVariable Long id, @RequestBody TransferReq req) {
        return R.ok(cardLifecycleService.transfer(id, req.targetMemberId(), req.reason()));
    }

    @PostMapping("/cards/{id}/surrender")
    @AuditLog("会员卡退卡结算")
    public R<Map<String, Object>> surrender(@PathVariable Long id, @RequestBody SurrenderReq req) {
        return R.ok(cardLifecycleService.surrender(id, req.amount(), req.reason()));
    }

    @GetMapping("/cards/flows")
    public R<PageResult<TenantCardFlow>> flows(@RequestParam(defaultValue = "1") int page,
                                               @RequestParam(defaultValue = "20") int size,
                                               @RequestParam(required = false) Long memberId,
                                               @RequestParam(required = false) Long cardId) {
        return R.ok(memberCardService.cardFlows(page, size, memberId, cardId));
    }

    @GetMapping("/cards/expiring")
    public R<Map<String, Object>> expiring(@RequestParam(defaultValue = "7") int days) {
        return R.ok(memberCardService.expiringCards(days));
    }
}
