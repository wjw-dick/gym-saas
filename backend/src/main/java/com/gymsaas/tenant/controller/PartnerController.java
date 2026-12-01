package com.gymsaas.tenant.controller;

import com.gymsaas.common.api.PageResult;
import com.gymsaas.common.api.R;
import com.gymsaas.common.security.AuthContext;
import com.gymsaas.tenant.entity.TenantChannelReport;
import com.gymsaas.tenant.entity.TenantSupplyOrder;
import com.gymsaas.tenant.entity.TenantSupplierStatement;
import com.gymsaas.tenant.mapper.TenantChannelReportMapper;
import com.gymsaas.tenant.mapper.TenantSupplyOrderMapper;
import com.gymsaas.tenant.mapper.TenantSupplierStatementMapper;
import com.gymsaas.tenant.service.MarketingService;
import com.gymsaas.tenant.service.PartnerAuthService;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class PartnerController {

    private final PartnerAuthService partnerAuthService;
    private final TenantSupplyOrderMapper supplyOrderMapper;
    private final TenantSupplierStatementMapper statementMapper;
    private final TenantChannelReportMapper channelReportMapper;
    private final MarketingService marketingService;

    public record LoginReq(String tenantCode, String phone, String code) {
    }

    public record ReportReq(String customerName, String customerPhone, BigDecimal amount) {
    }

    public record WithdrawReq(BigDecimal amount, String accountName, String accountNo, String bankName) {
    }

    @PostMapping("/supplier/auth/login")
    public R<Map<String, Object>> supplierLogin(@RequestBody LoginReq req) {
        return R.ok(partnerAuthService.supplierLogin(req.tenantCode(), req.phone(), req.code()));
    }

    @GetMapping("/supplier/orders")
    public R<PageResult<TenantSupplyOrder>> supplierOrders(@RequestParam(defaultValue = "1") int page,
                                                           @RequestParam(defaultValue = "20") int size) {
        return R.ok(PageResult.of(supplyOrderMapper.selectPage(
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(page, size),
                Wrappers.<TenantSupplyOrder>lambdaQuery()
                        .eq(TenantSupplyOrder::getSupplierId, AuthContext.accountId())
                        .orderByDesc(TenantSupplyOrder::getId))));
    }

    @GetMapping("/supplier/statements")
    public R<List<TenantSupplierStatement>> supplierStatements() {
        return R.ok(statementMapper.selectList(Wrappers.<TenantSupplierStatement>lambdaQuery()
                .eq(TenantSupplierStatement::getSupplierId, AuthContext.accountId())
                .orderByDesc(TenantSupplierStatement::getId)));
    }

    @PostMapping("/channel/auth/login")
    public R<Map<String, Object>> channelLogin(@RequestBody LoginReq req) {
        return R.ok(partnerAuthService.channelLogin(req.tenantCode(), req.phone(), req.code()));
    }

    @GetMapping("/channel/reports")
    public R<PageResult<TenantChannelReport>> channelReports(@RequestParam(defaultValue = "1") int page,
                                                             @RequestParam(defaultValue = "20") int size) {
        return R.ok(PageResult.of(channelReportMapper.selectPage(
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(page, size),
                Wrappers.<TenantChannelReport>lambdaQuery()
                        .eq(TenantChannelReport::getChannelId, AuthContext.accountId())
                        .orderByDesc(TenantChannelReport::getId))));
    }

    @PostMapping("/channel/reports")
    public R<TenantChannelReport> submitChannelReport(@RequestBody ReportReq req) {
        return R.ok(marketingService.submitReport(AuthContext.accountId(), req.customerName(),
                req.customerPhone(), req.amount()));
    }

    @GetMapping("/channel/summary")
    public R<Map<String, Object>> channelSummary() {
        return R.ok(marketingService.channelSummary(AuthContext.accountId()));
    }

    @GetMapping("/channel/commissions")
    public R<List<com.gymsaas.tenant.entity.TenantCommissionFlow>> channelCommissions() {
        return R.ok(marketingService.commissions(AuthContext.accountId()));
    }

    @GetMapping("/channel/sub-channels")
    public R<List<com.gymsaas.tenant.entity.TenantChannel>> channelSubChannels() {
        return R.ok(marketingService.subChannels(AuthContext.accountId()));
    }

    @GetMapping("/channel/withdrawals")
    public R<List<com.gymsaas.tenant.entity.TenantChannelWithdrawal>> channelWithdrawals() {
        return R.ok(marketingService.withdrawals(AuthContext.accountId()));
    }

    @PostMapping("/channel/withdrawals")
    public R<com.gymsaas.tenant.entity.TenantChannelWithdrawal> applyWithdrawal(@RequestBody WithdrawReq req) {
        return R.ok(marketingService.applyWithdrawal(AuthContext.accountId(), req.amount(),
                req.accountName(), req.accountNo(), req.bankName()));
    }
}
