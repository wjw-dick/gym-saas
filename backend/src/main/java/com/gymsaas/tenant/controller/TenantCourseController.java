package com.gymsaas.tenant.controller;

import com.gymsaas.common.api.PageResult;
import com.gymsaas.common.api.R;
import com.gymsaas.common.audit.AuditLog;
import com.gymsaas.tenant.entity.TenantCourse;
import com.gymsaas.tenant.entity.TenantEvaluation;
import com.gymsaas.tenant.entity.TenantSchedule;
import com.gymsaas.tenant.service.BookingService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/tenant")
@RequiredArgsConstructor
public class TenantCourseController {

    private final BookingService bookingService;

    public record CancelReq(String reason) {
    }

    public record CheckinReq(String qrCode, Long bookingId, Long storeId) {
    }

    public record ManualCheckinReq(String reason) {
    }

    public record EvaluateReq(Long memberId, Long scheduleId, Integer score, String content) {
    }

    public record CoachRejectReq(String reason, java.time.LocalDateTime alternativeTime) {
    }

    @GetMapping("/courses")
    public R<List<TenantCourse>> courses() {
        return R.ok(bookingService.courses());
    }

    @PostMapping("/courses")
    @AuditLog("新增课程")
    public R<TenantCourse> createCourse(@RequestBody TenantCourse course) {
        return R.ok(bookingService.saveCourse(course));
    }

    @PutMapping("/courses/{id}")
    @AuditLog("编辑课程")
    public R<TenantCourse> updateCourse(@PathVariable Long id, @RequestBody TenantCourse course) {
        course.setId(id);
        return R.ok(bookingService.saveCourse(course));
    }

    @GetMapping("/schedules")
    public R<PageResult<TenantSchedule>> schedules(@RequestParam(defaultValue = "1") int page,
                                                   @RequestParam(defaultValue = "20") int size,
                                                   @RequestParam(required = false)
                                                   @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                                   @RequestParam(required = false) Long storeId,
                                                   @RequestParam(required = false) String status) {
        return R.ok(bookingService.schedulePage(page, size, date, storeId, status));
    }

    @PostMapping("/schedules")
    @AuditLog("新增排课")
    public R<TenantSchedule> createSchedule(@RequestBody TenantSchedule schedule) {
        return R.ok(bookingService.saveSchedule(schedule));
    }

    @PutMapping("/schedules/{id}")
    @AuditLog("编辑排课")
    public R<TenantSchedule> updateSchedule(@PathVariable Long id, @RequestBody TenantSchedule schedule) {
        schedule.setId(id);
        return R.ok(bookingService.saveSchedule(schedule));
    }

    @PostMapping("/schedules/{id}/publish")
    @AuditLog("发布课表")
    public R<TenantSchedule> publish(@PathVariable Long id) {
        return R.ok(bookingService.publish(id));
    }

    @PostMapping("/schedules/{id}/cancel")
    @AuditLog("停课")
    public R<TenantSchedule> cancelSchedule(@PathVariable Long id, @RequestBody(required = false) CancelReq req) {
        return R.ok(bookingService.cancelSchedule(id, req == null ? null : req.reason()));
    }

    @GetMapping("/bookings")
    public R<PageResult<Map<String, Object>>> bookings(@RequestParam(defaultValue = "1") int page,
                                                       @RequestParam(defaultValue = "20") int size,
                                                       @RequestParam(required = false) Long scheduleId,
                                                       @RequestParam(required = false) String status,
                                                       @RequestParam(required = false)
                                                       @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return R.ok(bookingService.bookingPage(page, size, scheduleId, status, date));
    }

    @PostMapping("/bookings/checkin")
    @AuditLog("扫码核销")
    public R<Map<String, Object>> checkin(@RequestBody CheckinReq req) {
        return R.ok(bookingService.checkin(req.qrCode(), req.bookingId(), req.storeId()));
    }

    @PostMapping("/bookings/{id}/manual-checkin")
    @AuditLog("前台补签")
    public R<Void> manualCheckin(@PathVariable Long id, @RequestBody ManualCheckinReq req) {
        bookingService.manualCheckin(id, req.reason());
        return R.ok();
    }

    @PostMapping("/bookings/{id}/no-show")
    @AuditLog("标记爽约")
    public R<Void> noShow(@PathVariable Long id) {
        bookingService.markNoShow(id);
        return R.ok();
    }

    @PostMapping("/bookings/{id}/coach-confirm")
    @AuditLog("教练确认私教预约")
    public R<com.gymsaas.tenant.entity.TenantBooking> coachConfirm(@PathVariable Long id) {
        return R.ok(bookingService.coachConfirm(id));
    }

    @PostMapping("/bookings/{id}/coach-reject")
    @AuditLog("教练拒绝私教预约")
    public R<com.gymsaas.tenant.entity.TenantBooking> coachReject(@PathVariable Long id,
                                                                  @RequestBody CoachRejectReq req) {
        return R.ok(bookingService.coachReject(id, req.reason(), req.alternativeTime()));
    }

    @GetMapping("/evaluations")
    public R<List<TenantEvaluation>> evaluations(@RequestParam(required = false) Long scheduleId) {
        return R.ok(bookingService.evaluations(scheduleId));
    }

    @PostMapping("/evaluations")
    public R<TenantEvaluation> evaluate(@RequestBody EvaluateReq req) {
        return R.ok(bookingService.evaluate(req.memberId(), req.scheduleId(), req.score(), req.content()));
    }

    @GetMapping("/stats/attendance")
    public R<Map<String, Object>> attendance(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return R.ok(bookingService.attendanceStats(date));
    }
}
