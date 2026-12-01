package com.gymsaas.tenant.controller;

import com.gymsaas.common.api.PageResult;
import com.gymsaas.common.api.R;
import com.gymsaas.common.audit.AuditLog;
import com.gymsaas.tenant.entity.*;
import com.gymsaas.tenant.service.SupplyService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/tenant")
@RequiredArgsConstructor
public class TenantSupplyController {

    private final SupplyService supplyService;

    public record StatusReq(String status) {
    }

    public record StatementReq(Long supplierId, String period) {
    }

    public record ConfirmReq(BigDecimal supplierAmount, String remark) {
    }

    public record PayReq(BigDecimal amount, String remark) {
    }

    @GetMapping("/suppliers")
    public R<PageResult<TenantSupplier>> suppliers(@RequestParam(defaultValue = "1") int page,
                                                   @RequestParam(defaultValue = "20") int size,
                                                   @RequestParam(required = false) String keyword) {
        return R.ok(supplyService.suppliers(page, size, keyword));
    }

    @PostMapping("/suppliers")
    @AuditLog("保存供应商")
    public R<TenantSupplier> saveSupplier(@RequestBody TenantSupplier supplier) {
        return R.ok(supplyService.saveSupplier(supplier));
    }

    @GetMapping("/purchase-orders")
    public R<List<TenantPurchaseOrder>> purchases() {
        return R.ok(supplyService.purchases());
    }

    @PostMapping("/purchase-orders")
    @AuditLog("创建采购单")
    public R<TenantPurchaseOrder> savePurchase(@RequestBody TenantPurchaseOrder order) {
        return R.ok(supplyService.savePurchase(order));
    }

    @GetMapping("/supply-orders")
    public R<PageResult<TenantSupplyOrder>> supplyOrders(@RequestParam(defaultValue = "1") int page,
                                                         @RequestParam(defaultValue = "20") int size,
                                                         @RequestParam(required = false) Long supplierId,
                                                         @RequestParam(required = false) String status) {
        return R.ok(supplyService.supplyOrders(page, size, supplierId, status));
    }

    @PostMapping("/supply-orders")
    @AuditLog("创建供货单")
    public R<TenantSupplyOrder> saveSupplyOrder(@RequestBody TenantSupplyOrder order) {
        return R.ok(supplyService.saveSupplyOrder(order));
    }

    @PutMapping("/supply-orders/{id}/status")
    @AuditLog("供货单状态流转")
    public R<TenantSupplyOrder> updateSupplyStatus(@PathVariable Long id, @RequestBody StatusReq req) {
        return R.ok(supplyService.updateSupplyStatus(id, req.status()));
    }

    @GetMapping("/supplier-statements")
    public R<List<TenantSupplierStatement>> statements(@RequestParam(required = false) Long supplierId) {
        return R.ok(supplyService.statements(supplierId));
    }

    @PostMapping("/supplier-statements/generate")
    @AuditLog("生成供应商对账单")
    public R<TenantSupplierStatement> generate(@RequestBody StatementReq req) {
        return R.ok(supplyService.generateStatement(req.supplierId(), req.period()));
    }

    @PostMapping("/supplier-statements/{id}/confirm")
    @AuditLog("确认供应商对账单")
    public R<TenantSupplierStatement> confirm(@PathVariable Long id, @RequestBody ConfirmReq req) {
        return R.ok(supplyService.confirmStatement(id, req.supplierAmount(), req.remark()));
    }

    @PostMapping("/supplier-statements/{id}/pay")
    @AuditLog("供应商对账付款")
    public R<TenantSupplierStatement> pay(@PathVariable Long id, @RequestBody PayReq req) {
        return R.ok(supplyService.payStatement(id, req.amount(), req.remark()));
    }

    @GetMapping("/supplier-summary")
    public R<Map<String, Object>> summary() {
        return R.ok(Map.of("supplierCount", supplyService.suppliers(1, 1, null).getTotal()));
    }
}
