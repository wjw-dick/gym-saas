package com.gymsaas.tenant.controller;

import com.gymsaas.common.api.PageResult;
import com.gymsaas.common.api.R;
import com.gymsaas.common.audit.AuditLog;
import com.gymsaas.tenant.entity.*;
import com.gymsaas.tenant.service.MarketingService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/tenant")
@RequiredArgsConstructor
public class TenantMarketingController {

    private final MarketingService marketingService;

    public record ReceiveReq(Long memberId) {
    }

    public record ReportReq(Long channelId, String customerName, String customerPhone, BigDecimal amount) {
    }

    public record ApproveReq(Boolean approved, String remark) {
    }

    public record WithdrawReviewReq(Boolean approved, String remark) {
    }

    @GetMapping("/coupons")
    public R<PageResult<TenantCoupon>> coupons(@RequestParam(defaultValue = "1") int page,
                                               @RequestParam(defaultValue = "20") int size,
                                               @RequestParam(required = false) String status) {
        return R.ok(marketingService.coupons(page, size, status));
    }

    @PostMapping("/coupons")
    @AuditLog("保存优惠券")
    public R<TenantCoupon> saveCoupon(@RequestBody TenantCoupon coupon) {
        return R.ok(marketingService.saveCoupon(coupon));
    }

    @PostMapping("/coupons/{id}/receive")
    @AuditLog("发放优惠券")
    public R<TenantMemberCoupon> receive(@PathVariable Long id, @RequestBody ReceiveReq req) {
        return R.ok(marketingService.receive(req.memberId(), id));
    }

    @GetMapping("/members/{memberId}/coupons")
    public R<List<Map<String, Object>>> memberCoupons(@PathVariable Long memberId) {
        return R.ok(marketingService.myCoupons(memberId));
    }

    @GetMapping("/channels")
    public R<List<TenantChannel>> channels() {
        return R.ok(marketingService.channels());
    }

    @PostMapping("/channels")
    @AuditLog("保存渠道商")
    public R<TenantChannel> saveChannel(@RequestBody TenantChannel channel) {
        return R.ok(marketingService.saveChannel(channel));
    }

    @GetMapping("/channel-reports")
    public R<PageResult<TenantChannelReport>> reports(@RequestParam(defaultValue = "1") int page,
                                                      @RequestParam(defaultValue = "20") int size,
                                                      @RequestParam(required = false) Long channelId,
                                                      @RequestParam(required = false) String status) {
        return R.ok(marketingService.channelReports(page, size, channelId, status));
    }

    @PostMapping("/channel-reports")
    @AuditLog("渠道报单")
    public R<TenantChannelReport> submitReport(@RequestBody ReportReq req) {
        return R.ok(marketingService.submitReport(req.channelId(), req.customerName(),
                req.customerPhone(), req.amount()));
    }

    @PostMapping("/channel-reports/{id}/approve")
    @AuditLog("渠道报单审核")
    public R<TenantChannelReport> approveReport(@PathVariable Long id, @RequestBody ApproveReq req) {
        return R.ok(marketingService.approveReport(id, Boolean.TRUE.equals(req.approved()), req.remark()));
    }

    @GetMapping("/commissions")
    public R<List<TenantCommissionFlow>> commissions(@RequestParam(required = false) Long channelId) {
        return R.ok(marketingService.commissions(channelId));
    }

    @GetMapping("/channels/{id}/summary")
    public R<Map<String, Object>> channelSummary(@PathVariable Long id) {
        return R.ok(marketingService.channelSummary(id));
    }

    @GetMapping("/channels/{id}/sub-channels")
    public R<List<TenantChannel>> subChannels(@PathVariable Long id) {
        return R.ok(marketingService.subChannels(id));
    }

    @GetMapping("/channel-withdrawals")
    public R<List<TenantChannelWithdrawal>> withdrawals(@RequestParam(required = false) Long channelId) {
        return R.ok(marketingService.withdrawals(channelId));
    }

    @PostMapping("/channel-withdrawals/{id}/review")
    @AuditLog("渠道提现审核")
    public R<TenantChannelWithdrawal> reviewWithdrawal(@PathVariable Long id,
                                                       @RequestBody WithdrawReviewReq req) {
        return R.ok(marketingService.reviewWithdrawal(id, Boolean.TRUE.equals(req.approved()), req.remark()));
    }
}
