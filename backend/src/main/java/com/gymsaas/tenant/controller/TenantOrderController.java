package com.gymsaas.tenant.controller;

import com.gymsaas.common.api.PageResult;
import com.gymsaas.common.api.R;
import com.gymsaas.common.audit.AuditLog;
import com.gymsaas.tenant.entity.TenantOrder;
import com.gymsaas.tenant.entity.TenantRefund;
import com.gymsaas.tenant.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/tenant")
@RequiredArgsConstructor
public class TenantOrderController {

    private final OrderService orderService;

    public record PayReq(String channel) {
    }

    public record RefundReq(BigDecimal amount, String reason) {
    }

    public record ApproveReq(Boolean approved, String remark) {
    }

    @GetMapping("/orders")
    public R<PageResult<TenantOrder>> orders(@RequestParam(defaultValue = "1") int page,
                                             @RequestParam(defaultValue = "20") int size,
                                             @RequestParam(required = false) String status,
                                             @RequestParam(required = false) String bizType,
                                             @RequestParam(required = false) String keyword) {
        return R.ok(orderService.page(page, size, status, bizType, keyword));
    }

    @GetMapping("/orders/{id}")
    public R<TenantOrder> order(@PathVariable Long id) {
        return R.ok(orderService.get(id));
    }

    @PostMapping("/orders/{id}/pay")
    @AuditLog("前台收款")
    public R<TenantOrder> pay(@PathVariable Long id, @RequestBody(required = false) PayReq req) {
        return R.ok(orderService.offlinePay(id, req == null ? "OFFLINE" : req.channel()));
    }

    @PostMapping("/orders/{id}/close")
    @AuditLog("关闭订单")
    public R<TenantOrder> close(@PathVariable Long id) {
        return R.ok(orderService.close(id));
    }

    @PostMapping("/orders/{id}/refund")
    @AuditLog("发起退款")
    public R<TenantRefund> refund(@PathVariable Long id, @RequestBody RefundReq req) {
        return R.ok(orderService.applyRefund(id, req.amount(), req.reason()));
    }

    @GetMapping("/refunds")
    public R<PageResult<TenantRefund>> refunds(@RequestParam(defaultValue = "1") int page,
                                               @RequestParam(defaultValue = "20") int size,
                                               @RequestParam(required = false) String status) {
        return R.ok(orderService.refundPage(page, size, status));
    }

    @PostMapping("/refunds/{id}/approve")
    @AuditLog("退款审批")
    public R<TenantRefund> approve(@PathVariable Long id, @RequestBody ApproveReq req) {
        return R.ok(orderService.approveRefund(id, Boolean.TRUE.equals(req.approved()), req.remark()));
    }
}
