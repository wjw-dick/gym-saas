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
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class SupplyService {

    private final TenantSupplierMapper supplierMapper;
    private final TenantPurchaseOrderMapper purchaseMapper;
    private final TenantSupplyOrderMapper supplyMapper;
    private final TenantSupplierStatementMapper statementMapper;

    public PageResult<TenantSupplier> suppliers(int page, int size, String keyword) {
        return PageResult.of(supplierMapper.selectPage(new Page<>(page, size),
                Wrappers.<TenantSupplier>lambdaQuery()
                        .like(keyword != null && !keyword.isBlank(), TenantSupplier::getName, keyword)
                        .orderByDesc(TenantSupplier::getId)));
    }

    public TenantSupplier saveSupplier(TenantSupplier supplier) {
        if (supplier.getId() == null) {
            supplier.setTenantId(TenantContext.require());
            supplier.setStatus("ENABLED");
            if (supplier.getRating() == null) {
                supplier.setRating(new BigDecimal("5.00"));
            }
            supplierMapper.insert(supplier);
        } else {
            supplierMapper.updateById(supplier);
        }
        return supplier;
    }

    public List<TenantPurchaseOrder> purchases() {
        return purchaseMapper.selectList(Wrappers.<TenantPurchaseOrder>lambdaQuery()
                .orderByDesc(TenantPurchaseOrder::getId));
    }

    public TenantPurchaseOrder savePurchase(TenantPurchaseOrder order) {
        order.setTenantId(TenantContext.require());
        order.setOrderNo("PO" + System.currentTimeMillis());
        order.setStatus("CREATED");
        purchaseMapper.insert(order);
        return order;
    }

    public PageResult<TenantSupplyOrder> supplyOrders(int page, int size, Long supplierId, String status) {
        return PageResult.of(supplyMapper.selectPage(new Page<>(page, size),
                Wrappers.<TenantSupplyOrder>lambdaQuery()
                        .eq(supplierId != null, TenantSupplyOrder::getSupplierId, supplierId)
                        .eq(status != null && !status.isBlank(), TenantSupplyOrder::getStatus, status)
                        .orderByDesc(TenantSupplyOrder::getId)));
    }

    public TenantSupplyOrder saveSupplyOrder(TenantSupplyOrder order) {
        order.setTenantId(TenantContext.require());
        order.setOrderNo("SO" + System.currentTimeMillis()
                + String.format("%03d", ThreadLocalRandom.current().nextInt(1000)));
        order.setStatus("PENDING");
        supplyMapper.insert(order);
        return order;
    }

    @Transactional
    public TenantSupplyOrder updateSupplyStatus(Long id, String status) {
        TenantSupplyOrder order = supplyMapper.selectById(id);
        if (order == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "供货单不存在");
        }
        List<String> flow = List.of("PENDING", "CONFIRMED", "SHIPPED", "RECEIVED", "RECONCILED");
        int current = flow.indexOf(order.getStatus());
        int target = flow.indexOf(status);
        if (target < 0 || (current >= 0 && target < current)) {
            throw new BizException(ErrorCode.PARAM_ERROR, "不支持的供货单状态流转");
        }
        order.setStatus(status);
        supplyMapper.updateById(order);
        return order;
    }

    public List<TenantSupplierStatement> statements(Long supplierId) {
        return statementMapper.selectList(Wrappers.<TenantSupplierStatement>lambdaQuery()
                .eq(supplierId != null, TenantSupplierStatement::getSupplierId, supplierId)
                .orderByDesc(TenantSupplierStatement::getId));
    }

    @Transactional
    public TenantSupplierStatement generateStatement(Long supplierId, String period) {
        TenantSupplier supplier = supplierMapper.selectById(supplierId);
        if (supplier == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "供应商不存在");
        }
        String targetPeriod = period == null || period.isBlank()
                ? LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM")) : period;
        Long exists = statementMapper.selectCount(Wrappers.<TenantSupplierStatement>lambdaQuery()
                .eq(TenantSupplierStatement::getSupplierId, supplierId)
                .eq(TenantSupplierStatement::getPeriod, targetPeriod));
        if (exists > 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "该账期对账单已存在");
        }
        List<TenantSupplyOrder> orders = supplyMapper.selectList(Wrappers.<TenantSupplyOrder>lambdaQuery()
                .eq(TenantSupplyOrder::getSupplierId, supplierId)
                .in(TenantSupplyOrder::getStatus, "RECEIVED", "RECONCILED"));
        BigDecimal systemAmount = orders.stream().map(TenantSupplyOrder::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        TenantSupplierStatement statement = new TenantSupplierStatement();
        statement.setTenantId(TenantContext.require());
        statement.setSupplierId(supplierId);
        statement.setPeriod(targetPeriod);
        statement.setSystemAmount(systemAmount);
        statement.setSupplierAmount(systemAmount);
        statement.setDiffAmount(BigDecimal.ZERO);
        statement.setStatus("PENDING");
        statementMapper.insert(statement);
        return statement;
    }

    @Transactional
    public TenantSupplierStatement confirmStatement(Long id, BigDecimal supplierAmount, String remark) {
        TenantSupplierStatement statement = statementMapper.selectById(id);
        if (statement == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "对账单不存在");
        }
        if (supplierAmount == null) {
            supplierAmount = statement.getSystemAmount();
        }
        BigDecimal diff = supplierAmount.subtract(statement.getSystemAmount());
        if (diff.compareTo(BigDecimal.ZERO) != 0 && (remark == null || remark.isBlank())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "存在差异，必须填写人工确认说明");
        }
        statement.setSupplierAmount(supplierAmount);
        statement.setDiffAmount(diff);
        statement.setConfirmRemark(remark);
        statement.setStatus("CONFIRMED");
        statementMapper.updateById(statement);
        return statement;
    }

    @Transactional
    public TenantSupplierStatement payStatement(Long id, BigDecimal amount, String remark) {
        TenantSupplierStatement statement = statementMapper.selectById(id);
        if (statement == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "对账单不存在");
        }
        if (!"CONFIRMED".equals(statement.getStatus()) && !"PAID".equals(statement.getStatus())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "对账单需先确认后才能付款");
        }
        if ("PAID".equals(statement.getStatus())) {
            return statement;
        }
        BigDecimal pay = amount == null ? statement.getSupplierAmount() : amount;
        if (pay == null || pay.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "付款金额必须大于 0");
        }
        statement.setStatus("PAID");
        statement.setPaidAmount(pay);
        statement.setPaymentNo("SP" + System.currentTimeMillis());
        statement.setPaymentRemark(remark);
        statement.setPaidAt(LocalDateTime.now());
        statementMapper.updateById(statement);
        return statement;
    }
}
