package com.gymsaas.tenant.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.gymsaas.tenant.entity.*;
import com.gymsaas.tenant.mapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final TenantOrderMapper orderMapper;
    private final TenantMemberMapper memberMapper;
    private final TenantBookingMapper bookingMapper;
    private final TenantScheduleMapper scheduleMapper;
    private final TenantStoreMapper storeMapper;
    private final TenantRefundMapper refundMapper;
    private final TenantEvaluationMapper evaluationMapper;

    public Map<String, Object> overview(LocalDate start, LocalDate end) {
        LocalDate startDate = start == null ? LocalDate.now().minusDays(29) : start;
        LocalDate endDate = end == null ? LocalDate.now() : end;
        LocalDateTime startTime = startDate.atStartOfDay();
        LocalDateTime endTime = endDate.plusDays(1).atStartOfDay();

        List<TenantOrder> paidOrders = orderMapper.selectList(Wrappers.<TenantOrder>lambdaQuery()
                .eq(TenantOrder::getStatus, "PAID")
                .ge(TenantOrder::getPaidAt, startTime).lt(TenantOrder::getPaidAt, endTime));
        BigDecimal revenue = paidOrders.stream().map(TenantOrder::getPayAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        Long newMembers = memberMapper.selectCount(Wrappers.<TenantMember>lambdaQuery()
                .ge(TenantMember::getCreatedAt, startTime).lt(TenantMember::getCreatedAt, endTime));
        List<TenantBooking> bookings = bookingMapper.selectList(Wrappers.<TenantBooking>lambdaQuery()
                .ge(TenantBooking::getCreatedAt, startTime).lt(TenantBooking::getCreatedAt, endTime));
        long checkedIn = bookings.stream().filter(b -> "CHECKED_IN".equals(b.getStatus())).count();
        BigDecimal refundAmount = refundMapper.selectList(Wrappers.<TenantRefund>lambdaQuery()
                        .eq(TenantRefund::getStatus, "SUCCESS")
                        .ge(TenantRefund::getCreatedAt, startTime).lt(TenantRefund::getCreatedAt, endTime))
                .stream().map(TenantRefund::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

        List<Map<String, Object>> daily = new ArrayList<>();
        LocalDate cursor = startDate;
        while (!cursor.isAfter(endDate)) {
            LocalDateTime dayStart = cursor.atStartOfDay();
            LocalDateTime dayEnd = dayStart.plusDays(1);
            List<TenantOrder> dayOrders = paidOrders.stream()
                    .filter(o -> o.getPaidAt() != null && !o.getPaidAt().isBefore(dayStart) && o.getPaidAt().isBefore(dayEnd))
                    .toList();
            BigDecimal dayRevenue = dayOrders.stream().map(TenantOrder::getPayAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            long dayBookings = bookings.stream()
                    .filter(b -> b.getCreatedAt() != null && !b.getCreatedAt().isBefore(dayStart) && b.getCreatedAt().isBefore(dayEnd))
                    .count();
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("date", cursor.toString().substring(5));
            row.put("revenue", dayRevenue);
            row.put("orders", dayOrders.size());
            row.put("bookings", dayBookings);
            daily.add(row);
            cursor = cursor.plusDays(1);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("revenue", revenue);
        result.put("orderCount", paidOrders.size());
        result.put("newMembers", newMembers);
        result.put("bookingCount", bookings.size());
        result.put("checkedInCount", checkedIn);
        result.put("refundAmount", refundAmount);
        result.put("daily", daily);
        return result;
    }

    public List<Map<String, Object>> storeReport(LocalDate start, LocalDate end) {
        LocalDate startDate = start == null ? LocalDate.now().minusDays(29) : start;
        LocalDate endDate = end == null ? LocalDate.now() : end;
        List<TenantStore> stores = storeMapper.selectList(Wrappers.<TenantStore>lambdaQuery());
        List<TenantOrder> orders = orderMapper.selectList(Wrappers.<TenantOrder>lambdaQuery()
                .eq(TenantOrder::getStatus, "PAID")
                .ge(TenantOrder::getPaidAt, startDate.atStartOfDay())
                .lt(TenantOrder::getPaidAt, endDate.plusDays(1).atStartOfDay()));
        List<Map<String, Object>> result = new ArrayList<>();
        for (TenantStore store : stores) {
            List<TenantOrder> storeOrders = orders.stream()
                    .filter(o -> store.getId().equals(o.getStoreId())).toList();
            BigDecimal revenue = storeOrders.stream().map(TenantOrder::getPayAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("storeId", store.getId());
            row.put("storeName", store.getName());
            row.put("revenue", revenue);
            row.put("orderCount", storeOrders.size());
            row.put("memberCount", memberMapper.selectCount(Wrappers.<TenantMember>lambdaQuery()
                    .eq(TenantMember::getStoreId, store.getId())));
            result.add(row);
        }
        return result;
    }

    public List<Map<String, Object>> courseReport(LocalDate start, LocalDate end) {
        LocalDate startDate = start == null ? LocalDate.now().minusDays(29) : start;
        LocalDate endDate = end == null ? LocalDate.now() : end;
        List<TenantSchedule> schedules = scheduleMapper.selectList(Wrappers.<TenantSchedule>lambdaQuery()
                .ge(TenantSchedule::getStartTime, startDate.atStartOfDay())
                .lt(TenantSchedule::getStartTime, endDate.plusDays(1).atStartOfDay()));
        List<Map<String, Object>> result = new ArrayList<>();
        for (TenantSchedule schedule : schedules) {
            List<TenantBooking> bookings = bookingMapper.selectList(Wrappers.<TenantBooking>lambdaQuery()
                    .eq(TenantBooking::getScheduleId, schedule.getId()));
            long checkedIn = bookings.stream().filter(b -> "CHECKED_IN".equals(b.getStatus())).count();
            long cancelled = bookings.stream().filter(b -> "CANCELLED".equals(b.getStatus())).count();
            long noShow = bookings.stream().filter(b -> "NO_SHOW".equals(b.getStatus())).count();
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("scheduleId", schedule.getId());
            row.put("title", schedule.getTitle());
            row.put("startTime", schedule.getStartTime());
            row.put("quota", schedule.getQuota());
            row.put("booked", bookings.size());
            row.put("checkedIn", checkedIn);
            row.put("cancelled", cancelled);
            row.put("noShow", noShow);
            row.put("attendanceRate", bookings.isEmpty() ? 0
                    : Math.round(checkedIn * 1000.0 / Math.max(1, bookings.size())) / 10.0);
            result.add(row);
        }
        return result;
    }

    public Map<String, Object> memberReport(LocalDate start, LocalDate end) {
        LocalDate startDate = start == null ? LocalDate.now().minusDays(29) : start;
        LocalDate endDate = end == null ? LocalDate.now() : end;
        Long total = memberMapper.selectCount(Wrappers.lambdaQuery());
        Long newMembers = memberMapper.selectCount(Wrappers.<TenantMember>lambdaQuery()
                .ge(TenantMember::getCreatedAt, startDate.atStartOfDay())
                .lt(TenantMember::getCreatedAt, endDate.plusDays(1).atStartOfDay()));
        List<TenantOrder> orders = orderMapper.selectList(Wrappers.<TenantOrder>lambdaQuery()
                .eq(TenantOrder::getStatus, "PAID")
                .ge(TenantOrder::getPaidAt, startDate.atStartOfDay())
                .lt(TenantOrder::getPaidAt, endDate.plusDays(1).atStartOfDay()));
        long active = orders.stream().map(TenantOrder::getMemberId).distinct().count();
        List<Map<String, Object>> coaches = evaluationMapper.selectList(Wrappers.<TenantEvaluation>lambdaQuery()
                        .ge(TenantEvaluation::getCreatedAt, startDate.atStartOfDay()))
                .stream().collect(Collectors.groupingBy(TenantEvaluation::getCoachId))
                .entrySet().stream().map(entry -> {
                    double avg = entry.getValue().stream().mapToInt(TenantEvaluation::getScore).average().orElse(0);
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("coachId", entry.getKey());
                    row.put("evaluations", entry.getValue().size());
                    row.put("avgScore", Math.round(avg * 10) / 10.0);
                    return row;
                }).collect(Collectors.toList());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", total);
        result.put("newMembers", newMembers);
        result.put("activeMembers", active);
        result.put("coachEvaluations", coaches);
        return result;
    }
}
