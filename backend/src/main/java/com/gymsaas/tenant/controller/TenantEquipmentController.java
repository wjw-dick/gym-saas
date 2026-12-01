package com.gymsaas.tenant.controller;

import com.gymsaas.common.api.PageResult;
import com.gymsaas.common.api.R;
import com.gymsaas.common.audit.AuditLog;
import com.gymsaas.tenant.entity.*;
import com.gymsaas.tenant.service.EquipmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/tenant")
@RequiredArgsConstructor
public class TenantEquipmentController {

    private final EquipmentService equipmentService;

    public record FinishReq(String photos, String remark) {
    }

    public record RepairStatusReq(String status, String assigneeName) {
    }

    @GetMapping("/equipment")
    public R<PageResult<TenantEquipment>> equipment(@RequestParam(defaultValue = "1") int page,
                                                    @RequestParam(defaultValue = "20") int size,
                                                    @RequestParam(required = false) Long storeId,
                                                    @RequestParam(required = false) String keyword) {
        return R.ok(equipmentService.equipmentPage(page, size, storeId, keyword));
    }

    @PostMapping("/equipment")
    @AuditLog("新增器械")
    public R<TenantEquipment> createEquipment(@RequestBody TenantEquipment equipment) {
        return R.ok(equipmentService.saveEquipment(equipment));
    }

    @PutMapping("/equipment/{id}")
    @AuditLog("编辑器械")
    public R<TenantEquipment> updateEquipment(@PathVariable Long id, @RequestBody TenantEquipment equipment) {
        equipment.setId(id);
        return R.ok(equipmentService.saveEquipment(equipment));
    }

    @DeleteMapping("/equipment/{id}")
    @AuditLog("删除器械")
    public R<Void> deleteEquipment(@PathVariable Long id) {
        equipmentService.deleteEquipment(id);
        return R.ok();
    }

    @GetMapping("/inspection-plans")
    public R<List<TenantInspectionPlan>> plans() {
        return R.ok(equipmentService.plans());
    }

    @PostMapping("/inspection-plans")
    @AuditLog("保存巡检计划")
    public R<TenantInspectionPlan> savePlan(@RequestBody TenantInspectionPlan plan) {
        return R.ok(equipmentService.savePlan(plan));
    }

    @PostMapping("/inspection-tasks/generate")
    @AuditLog("生成巡检任务")
    public R<Map<String, Object>> generateTasks() {
        return R.ok(Map.of("created", equipmentService.generateTasks()));
    }

    @GetMapping("/inspection-tasks")
    public R<PageResult<TenantInspectionTask>> tasks(@RequestParam(defaultValue = "1") int page,
                                                     @RequestParam(defaultValue = "20") int size,
                                                     @RequestParam(required = false) String status,
                                                     @RequestParam(required = false) Boolean overdue) {
        return R.ok(equipmentService.taskPage(page, size, status, overdue));
    }

    @PostMapping("/inspection-tasks/{id}/finish")
    @AuditLog("完成巡检")
    public R<TenantInspectionTask> finish(@PathVariable Long id, @RequestBody FinishReq req) {
        return R.ok(equipmentService.finishTask(id, req.photos(), req.remark()));
    }

    @GetMapping("/repairs")
    public R<PageResult<TenantRepairOrder>> repairs(@RequestParam(defaultValue = "1") int page,
                                                    @RequestParam(defaultValue = "20") int size,
                                                    @RequestParam(required = false) String status) {
        return R.ok(equipmentService.repairPage(page, size, status));
    }

    @PostMapping("/repairs")
    @AuditLog("提交报修")
    public R<TenantRepairOrder> createRepair(@RequestBody TenantRepairOrder repair) {
        return R.ok(equipmentService.saveRepair(repair));
    }

    @PutMapping("/repairs/{id}/status")
    @AuditLog("处理报修")
    public R<TenantRepairOrder> updateRepair(@PathVariable Long id, @RequestBody RepairStatusReq req) {
        return R.ok(equipmentService.updateRepairStatus(id, req.status(), req.assigneeName()));
    }
}
