package com.gymsaas.tenant.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gymsaas.common.api.BizException;
import com.gymsaas.common.api.ErrorCode;
import com.gymsaas.common.api.PageResult;
import com.gymsaas.common.tenant.TenantContext;
import com.gymsaas.tenant.entity.*;
import com.gymsaas.tenant.mapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class MarketingService {

    private final TenantCouponMapper couponMapper;
    private final TenantMemberCouponMapper memberCouponMapper;
    private final TenantChannelMapper channelMapper;
    private final TenantChannelReportMapper reportMapper;
    private final TenantCommissionFlowMapper commissionMapper;
    private final TenantChannelWithdrawalMapper withdrawalMapper;
    private final TenantMemberMapper memberMapper;
    private final TenantSystemService systemService;

    // ---------------- 优惠券 ----------------
    public PageResult<TenantCoupon> coupons(int page, int size, String status) {
        return PageResult.of(couponMapper.selectPage(new Page<>(page, size),
                Wrappers.<TenantCoupon>lambdaQuery()
                        .eq(status != null && !status.isBlank(), TenantCoupon::getStatus, status)
                        .orderByDesc(TenantCoupon::getId)));
    }

    public TenantCoupon saveCoupon(TenantCoupon coupon) {
        if (coupon.getId() == null) {
            coupon.setTenantId(TenantContext.require());
            coupon.setStatus(coupon.getStatus() == null ? "ENABLED" : coupon.getStatus());
            coupon.setReceivedCount(0);
            coupon.setUsedCount(0);
            if (coupon.getTotalCount() == null) {
                coupon.setTotalCount(100);
            }
            couponMapper.insert(coupon);
        } else {
            couponMapper.updateById(coupon);
        }
        return coupon;
    }

    @Transactional
    public TenantMemberCoupon receive(Long memberId, Long couponId) {
        if (memberMapper.selectById(memberId) == null) {
            throw new BizException(ErrorCode.MEMBER_NOT_FOUND);
        }
        TenantCoupon coupon = couponMapper.selectById(couponId);
        if (coupon == null || !"ENABLED".equals(coupon.getStatus())) {
            throw new BizException(ErrorCode.NOT_FOUND, "优惠券不存在或已停用");
        }
        if (coupon.getValidTo() != null && coupon.getValidTo().isBefore(LocalDate.now())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "优惠券已过期");
        }
        if (coupon.getReceivedCount() >= coupon.getTotalCount()) {
            throw new BizException(ErrorCode.PARAM_ERROR, "优惠券已领完");
        }
        Long exists = memberCouponMapper.selectCount(Wrappers.<TenantMemberCoupon>lambdaQuery()
                .eq(TenantMemberCoupon::getMemberId, memberId)
                .eq(TenantMemberCoupon::getCouponId, couponId));
        if (exists > 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "您已领取过该优惠券");
        }
        TenantMemberCoupon memberCoupon = new TenantMemberCoupon();
        memberCoupon.setTenantId(TenantContext.require());
        memberCoupon.setCouponId(couponId);
        memberCoupon.setMemberId(memberId);
        memberCoupon.setStatus("UNUSED");
        memberCouponMapper.insert(memberCoupon);
        coupon.setReceivedCount(coupon.getReceivedCount() + 1);
        couponMapper.updateById(coupon);
        return memberCoupon;
    }

    public List<Map<String, Object>> myCoupons(Long memberId) {
        return memberCouponMapper.selectList(Wrappers.<TenantMemberCoupon>lambdaQuery()
                        .eq(TenantMemberCoupon::getMemberId, memberId)
                        .orderByDesc(TenantMemberCoupon::getId))
                .stream().map(mc -> {
                    TenantCoupon coupon = couponMapper.selectById(mc.getCouponId());
                    return Map.<String, Object>of(
                            "id", mc.getId(),
                            "couponId", mc.getCouponId(),
                            "status", mc.getStatus(),
                            "receivedAt", mc.getReceivedAt(),
                            "name", coupon == null ? "" : coupon.getName(),
                            "type", coupon == null ? "" : coupon.getCouponType(),
                            "threshold", coupon == null ? BigDecimal.ZERO : coupon.getThresholdAmount(),
                            "discount", coupon == null ? BigDecimal.ZERO : coupon.getDiscountAmount(),
                            "validTo", coupon == null ? null : coupon.getValidTo()
                    );
                }).toList();
    }

    public List<TenantCoupon> availableCoupons() {
        return couponMapper.selectList(Wrappers.<TenantCoupon>lambdaQuery()
                .eq(TenantCoupon::getStatus, "ENABLED")
                .ge(TenantCoupon::getValidTo, LocalDate.now())
                .orderByDesc(TenantCoupon::getId));
    }

    // ---------------- 渠道商 ----------------
    public List<TenantChannel> channels() {
        return channelMapper.selectList(Wrappers.<TenantChannel>lambdaQuery()
                .orderByAsc(TenantChannel::getLevel).orderByDesc(TenantChannel::getId));
    }

    public TenantChannel saveChannel(TenantChannel channel) {
        if (channel.getId() == null) {
            channel.setTenantId(TenantContext.require());
            channel.setStatus("ENABLED");
            channel.setCreditUsed(BigDecimal.ZERO);
            if (channel.getPromoCode() == null || channel.getPromoCode().isBlank()) {
                channel.setPromoCode("CH" + ThreadLocalRandom.current().nextInt(100000, 999999));
            }
            channel.setLevel(channel.getParentId() == null || channel.getParentId() == 0 ? 1 : 2);
            channelMapper.insert(channel);
        } else {
            channelMapper.updateById(channel);
        }
        return channel;
    }

    public PageResult<TenantChannelReport> channelReports(int page, int size, Long channelId, String status) {
        return PageResult.of(reportMapper.selectPage(new Page<>(page, size),
                Wrappers.<TenantChannelReport>lambdaQuery()
                        .eq(channelId != null, TenantChannelReport::getChannelId, channelId)
                        .eq(status != null && !status.isBlank(), TenantChannelReport::getStatus, status)
                        .orderByDesc(TenantChannelReport::getId)));
    }

    @Transactional
    public TenantChannelReport submitReport(Long channelId, String customerName, String customerPhone, BigDecimal amount) {
        TenantChannel channel = channelMapper.selectById(channelId);
        if (channel == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "渠道商不存在");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "报单金额必须大于 0");
        }
        TenantChannelReport report = new TenantChannelReport();
        report.setTenantId(TenantContext.require());
        report.setChannelId(channelId);
        report.setReportNo("CR" + System.currentTimeMillis()
                + String.format("%03d", ThreadLocalRandom.current().nextInt(1000)));
        report.setCustomerName(customerName);
        report.setCustomerPhone(customerPhone);
        report.setAmount(amount);
        report.setStatus("SUBMITTED");
        report.setCommissionAmount(BigDecimal.ZERO);
        reportMapper.insert(report);
        return report;
    }

    @Transactional
    public TenantChannelReport approveReport(Long reportId, boolean approved, String remark) {
        TenantChannelReport report = reportMapper.selectById(reportId);
        if (report == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "报单不存在");
        }
        if (!"SUBMITTED".equals(report.getStatus())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "报单已处理");
        }
        TenantChannel channel = channelMapper.selectById(report.getChannelId());
        if (approved) {
            BigDecimal rate = effectiveRate(report.getAmount(),
                    channel == null ? BigDecimal.ZERO : channel.getCommissionRate());
            BigDecimal commission = report.getAmount().multiply(rate).divide(BigDecimal.valueOf(100), 2, java.math.RoundingMode.HALF_UP);
            report.setStatus("APPROVED");
            report.setCommissionAmount(commission);
            report.setAuditRemark(remark);
            reportMapper.updateById(report);

            TenantCommissionFlow flow = new TenantCommissionFlow();
            flow.setTenantId(report.getTenantId());
            flow.setChannelId(report.getChannelId());
            flow.setReportId(report.getId());
            flow.setAmount(commission);
            flow.setStatus("AVAILABLE");
            flow.setRemark("报单分佣 " + rate + "%");
            commissionMapper.insert(flow);

            if (channel != null && channel.getParentId() != null && channel.getParentId() > 0) {
                TenantChannel parent = channelMapper.selectById(channel.getParentId());
                if (parent != null && "ENABLED".equals(parent.getStatus())) {
                    BigDecimal parentRate = new BigDecimal(systemService.param("channelParentRate", "2"));
                    if (parentRate.compareTo(BigDecimal.ZERO) > 0) {
                        TenantCommissionFlow parentFlow = new TenantCommissionFlow();
                        parentFlow.setTenantId(report.getTenantId());
                        parentFlow.setChannelId(parent.getId());
                        parentFlow.setReportId(report.getId());
                        parentFlow.setAmount(report.getAmount().multiply(parentRate)
                                .divide(BigDecimal.valueOf(100), 2, java.math.RoundingMode.HALF_UP));
                        parentFlow.setStatus("AVAILABLE");
                        parentFlow.setRemark("下级「" + channel.getName() + "」报单分佣 " + parentRate + "%");
                        commissionMapper.insert(parentFlow);
                    }
                }
            }

            if (channel != null) {
                channel.setCreditUsed(channel.getCreditUsed().add(report.getAmount()));
                channelMapper.updateById(channel);
            }
        } else {
            report.setStatus("REJECTED");
            report.setAuditRemark(remark);
            reportMapper.updateById(report);
        }
        return report;
    }

    public List<TenantCommissionFlow> commissions(Long channelId) {
        return commissionMapper.selectList(Wrappers.<TenantCommissionFlow>lambdaQuery()
                .eq(channelId != null, TenantCommissionFlow::getChannelId, channelId)
                .orderByDesc(TenantCommissionFlow::getId));
    }

    public Map<String, Object> channelSummary(Long channelId) {
        TenantChannel channel = channelMapper.selectById(channelId);
        if (channel == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "渠道商不存在");
        }
        BigDecimal available = availableCommission(channelId);
        BigDecimal total = commissionMapper.selectList(Wrappers.<TenantCommissionFlow>lambdaQuery()
                        .eq(TenantCommissionFlow::getChannelId, channelId))
                .stream().map(TenantCommissionFlow::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal withdrawn = withdrawalMapper.selectList(Wrappers.<TenantChannelWithdrawal>lambdaQuery()
                        .eq(TenantChannelWithdrawal::getChannelId, channelId)
                        .eq(TenantChannelWithdrawal::getStatus, "PAID"))
                .stream().map(TenantChannelWithdrawal::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal pending = withdrawalMapper.selectList(Wrappers.<TenantChannelWithdrawal>lambdaQuery()
                        .eq(TenantChannelWithdrawal::getChannelId, channelId)
                        .eq(TenantChannelWithdrawal::getStatus, "PENDING"))
                .stream().map(TenantChannelWithdrawal::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        return Map.of("creditLimit", channel.getCreditLimit(), "creditUsed", channel.getCreditUsed(),
                "creditRemain", channel.getCreditLimit().subtract(channel.getCreditUsed()),
                "commissionAvailable", available, "commissionTotal", total,
                "commissionWithdrawn", withdrawn, "withdrawPending", pending,
                "promoCode", channel.getPromoCode());
    }

    public List<TenantChannel> subChannels(Long parentId) {
        return channelMapper.selectList(Wrappers.<TenantChannel>lambdaQuery()
                .eq(TenantChannel::getParentId, parentId)
                .orderByDesc(TenantChannel::getId));
    }

    public List<TenantChannelWithdrawal> withdrawals(Long channelId) {
        return withdrawalMapper.selectList(Wrappers.<TenantChannelWithdrawal>lambdaQuery()
                .eq(channelId != null, TenantChannelWithdrawal::getChannelId, channelId)
                .orderByDesc(TenantChannelWithdrawal::getId));
    }

    @Transactional
    public TenantChannelWithdrawal applyWithdrawal(Long channelId, BigDecimal amount,
                                                   String accountName, String accountNo, String bankName) {
        TenantChannel channel = channelMapper.selectById(channelId);
        if (channel == null || !"ENABLED".equals(channel.getStatus())) {
            throw new BizException(ErrorCode.NOT_FOUND, "渠道商不存在或已停用");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "提现金额必须大于 0");
        }
        BigDecimal available = availableCommission(channelId);
        if (amount.compareTo(available) > 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "可提现佣金不足，当前可提现 " + available);
        }
        TenantChannelWithdrawal withdrawal = new TenantChannelWithdrawal();
        withdrawal.setTenantId(TenantContext.require());
        withdrawal.setChannelId(channelId);
        withdrawal.setWithdrawNo("W" + System.currentTimeMillis()
                + String.format("%03d", ThreadLocalRandom.current().nextInt(1000)));
        withdrawal.setAmount(amount);
        withdrawal.setStatus("PENDING");
        withdrawal.setAccountName(accountName);
        withdrawal.setAccountNo(accountNo);
        withdrawal.setBankName(bankName);
        withdrawalMapper.insert(withdrawal);
        return withdrawal;
    }

    @Transactional
    public TenantChannelWithdrawal reviewWithdrawal(Long id, boolean approved, String remark) {
        TenantChannelWithdrawal withdrawal = withdrawalMapper.selectById(id);
        if (withdrawal == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "提现单不存在");
        }
        if (!"PENDING".equals(withdrawal.getStatus())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "提现单已处理");
        }
        if (approved) {
            withdrawal.setStatus("PAID");
            withdrawal.setPaidAt(LocalDateTime.now());
        } else {
            withdrawal.setStatus("REJECTED");
        }
        withdrawal.setRemark(remark);
        withdrawalMapper.updateById(withdrawal);
        return withdrawal;
    }

    private BigDecimal availableCommission(Long channelId) {
        BigDecimal available = commissionMapper.selectList(Wrappers.<TenantCommissionFlow>lambdaQuery()
                        .eq(TenantCommissionFlow::getChannelId, channelId)
                        .eq(TenantCommissionFlow::getStatus, "AVAILABLE"))
                .stream().map(TenantCommissionFlow::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal reserved = withdrawalMapper.selectList(Wrappers.<TenantChannelWithdrawal>lambdaQuery()
                        .eq(TenantChannelWithdrawal::getChannelId, channelId)
                        .in(TenantChannelWithdrawal::getStatus, "PENDING", "PAID"))
                .stream().map(TenantChannelWithdrawal::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        return available.subtract(reserved).max(BigDecimal.ZERO);
    }

    /**
     * 阶梯佣金：tenant param channelCommissionTiers 形如 0:5,20000:6,50000:8。
     */
    private BigDecimal effectiveRate(BigDecimal amount, BigDecimal fallback) {
        BigDecimal rate = fallback == null ? BigDecimal.ZERO : fallback;
        String tiers = systemService.param("channelCommissionTiers", "");
        if (tiers == null || tiers.isBlank()) {
            return rate;
        }
        for (String item : tiers.split(",")) {
            String[] pair = item.trim().split(":");
            if (pair.length != 2) {
                continue;
            }
            try {
                BigDecimal threshold = new BigDecimal(pair[0].trim());
                if (amount.compareTo(threshold) >= 0) {
                    BigDecimal tierRate = new BigDecimal(pair[1].trim());
                    if (tierRate.compareTo(BigDecimal.ZERO) > 0) {
                        rate = tierRate;
                    }
                }
            } catch (NumberFormatException ignored) {
                // 配置容错：忽略非法档位
            }
        }
        return rate;
    }
}
