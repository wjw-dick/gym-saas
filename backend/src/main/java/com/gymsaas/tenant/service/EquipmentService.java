package com.gymsaas.tenant.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gymsaas.common.api.BizException;
import com.gymsaas.common.api.ErrorCode;
import com.gymsaas.common.api.PageResult;
import com.gymsaas.common.security.AuthContext;
import com.gymsaas.common.tenant.TenantContext;
import com.gymsaas.platform.entity.PlatformTenant;
import com.gymsaas.platform.mapper.PlatformTenantMapper;
import com.gymsaas.tenant.entity.*;
import com.gymsaas.tenant.mapper.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class EquipmentService {

    private final TenantEquipmentMapper equipmentMapper;
    private final TenantInspectionPlanMapper planMapper;
    private final TenantInspectionTaskMapper taskMapper;
    private final TenantRepairOrderMapper repairMapper;
    private final PlatformTenantMapper platformTenantMapper;

    // ---------------- 器械台账 ----------------
    public PageResult<TenantEquipment> equipmentPage(int page, int size, Long storeId, String keyword) {
        Long scope = AuthContext.scopedStoreId();
        Long finalStore = scope != null ? scope : storeId;
        return PageResult.of(equipmentMapper.selectPage(new Page<>(page, size),
                Wrappers.<TenantEquipment>lambdaQuery()
                        .eq(finalStore != null, TenantEquipment::getStoreId, finalStore)
                        .like(keyword != null && !keyword.isBlank(), TenantEquipment::getName, keyword)
                        .orderByDesc(TenantEquipment::getId)));
    }

    public TenantEquipment saveEquipment(TenantEquipment equipment) {
        if (equipment.getId() == null) {
            equipment.setTenantId(TenantContext.require());
            equipment.setStatus(equipment.getStatus() == null ? "NORMAL" : equipment.getStatus());
            equipment.setQuantity(equipment.getQuantity() == null ? 1 : equipment.getQuantity());
            equipmentMapper.insert(equipment);
        } else {
            equipmentMapper.updateById(equipment);
        }
        return equipment;
    }

    public void deleteEquipment(Long id) {
        equipmentMapper.deleteById(id);
    }

    // ---------------- 巡检 ----------------
    public List<TenantInspectionPlan> plans() {
        return planMapper.selectList(Wrappers.<TenantInspectionPlan>lambdaQuery()
                .orderByDesc(TenantInspectionPlan::getId));
    }

    public TenantInspectionPlan savePlan(TenantInspectionPlan plan) {
        if (plan.getId() == null) {
            plan.setTenantId(TenantContext.require());
            plan.setStatus("ENABLED");
            plan.setNextDate(plan.getNextDate() == null ? LocalDate.now() : plan.getNextDate());
            planMapper.insert(plan);
        } else {
            planMapper.updateById(plan);
        }
        return plan;
    }

    @Transactional
    public int generateTasks() {
        List<TenantInspectionPlan> plans = planMapper.selectList(Wrappers.<TenantInspectionPlan>lambdaQuery()
                .eq(TenantInspectionPlan::getStatus, "ENABLED"));
        int created = 0;
        LocalDate today = LocalDate.now();
        for (TenantInspectionPlan plan : plans) {
            if (plan.getNextDate() != null && plan.getNextDate().isAfter(today)) {
                continue;
            }
            Long exists = taskMapper.selectCount(Wrappers.<TenantInspectionTask>lambdaQuery()
                    .eq(TenantInspectionTask::getPlanId, plan.getId())
                    .eq(TenantInspectionTask::getDueDate, today));
            if (exists == 0) {
                TenantInspectionTask task = new TenantInspectionTask();
                task.setTenantId(plan.getTenantId());
                task.setPlanId(plan.getId());
                task.setStoreId(plan.getStoreId());
                task.setDueDate(today);
                task.setStatus("PENDING");
                taskMapper.insert(task);
                created++;
            }
            plan.setNextDate(nextDate(plan.getCycleType(), today));
            planMapper.updateById(plan);
        }
        return created;
    }

    @Scheduled(cron = "0 5 0 * * ?")
    public void scheduledGenerateTasks() {
        List<PlatformTenant> tenants = platformTenantMapper.selectList(Wrappers.<PlatformTenant>lambdaQuery()
                .in(PlatformTenant::getStatus, "TRIAL", "NORMAL", "CREDIT_HOLD"));
        for (PlatformTenant tenant : tenants) {
            try {
                TenantContext.set(tenant.getId());
                generateTasks();
            } catch (Exception e) {
                log.warn("租户 {} 生成巡检任务失败", tenant.getTenantCode(), e);
            } finally {
                TenantContext.clear();
            }
        }
    }

    private LocalDate nextDate(String cycleType, LocalDate base) {
        return switch (cycleType == null ? "DAY" : cycleType) {
            case "WEEK" -> base.plusWeeks(1);
            case "MONTH" -> base.plusMonths(1);
            default -> base.plusDays(1);
        };
    }

    public PageResult<TenantInspectionTask> taskPage(int page, int size, String status, Boolean overdue) {
        var wrapper = Wrappers.<TenantInspectionTask>lambdaQuery()
                .eq(status != null && !status.isBlank(), TenantInspectionTask::getStatus, status)
                .orderByAsc(TenantInspectionTask::getDueDate);
        if (Boolean.TRUE.equals(overdue)) {
            wrapper.eq(TenantInspectionTask::getStatus, "PENDING").lt(TenantInspectionTask::getDueDate, LocalDate.now());
        }
        return PageResult.of(taskMapper.selectPage(new Page<>(page, size), wrapper));
    }

    @Transactional
    public TenantInspectionTask finishTask(Long id, String photos, String remark) {
        TenantInspectionTask task = taskMapper.selectById(id);
        if (task == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "巡检任务不存在");
        }
        task.setStatus("DONE");
        task.setPhotos(photos);
        task.setRemark(remark);
        task.setDoneAt(LocalDateTime.now());
        if (AuthContext.get() != null) {
            task.setInspectorId(AuthContext.accountId());
            task.setInspectorName(AuthContext.require().name());
        }
        taskMapper.updateById(task);
        return task;
    }

    // ---------------- 报修 ----------------
    public PageResult<TenantRepairOrder> repairPage(int page, int size, String status) {
        return PageResult.of(repairMapper.selectPage(new Page<>(page, size),
                Wrappers.<TenantRepairOrder>lambdaQuery()
                        .eq(status != null && !status.isBlank(), TenantRepairOrder::getStatus, status)
                        .orderByDesc(TenantRepairOrder::getId)));
    }

    public TenantRepairOrder saveRepair(TenantRepairOrder repair) {
        if (repair.getId() == null) {
            repair.setTenantId(TenantContext.require());
            repair.setStatus(repair.getStatus() == null ? "SUBMITTED" : repair.getStatus());
            repairMapper.insert(repair);
        } else {
            repairMapper.updateById(repair);
        }
        return repair;
    }

    @Transactional
    public TenantRepairOrder updateRepairStatus(Long id, String status, String assigneeName) {
        TenantRepairOrder repair = repairMapper.selectById(id);
        if (repair == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "报修工单不存在");
        }
        repair.setStatus(status);
        if (assigneeName != null) {
            repair.setAssigneeName(assigneeName);
        }
        if ("DONE".equals(status) && repair.getEquipmentId() != null) {
            TenantEquipment equipment = equipmentMapper.selectById(repair.getEquipmentId());
            if (equipment != null) {
                equipment.setStatus("NORMAL");
                equipmentMapper.updateById(equipment);
            }
        }
        repairMapper.updateById(repair);
        return repair;
    }
}
