package com.gymsaas.tenant.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.gymsaas.common.api.BizException;
import com.gymsaas.common.api.ErrorCode;
import com.gymsaas.common.tenant.TenantContext;
import com.gymsaas.tenant.entity.*;
import com.gymsaas.tenant.mapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class VenueService {

    private final TenantVenueMapper venueMapper;
    private final TenantVenueSlotMapper slotMapper;
    private final TenantMemberMapper memberMapper;
    private final TenantOrderMapper orderMapper;
    private final TenantStoreMapper storeMapper;
    private final com.gymsaas.platform.mapper.PlatformTenantMapper platformTenantMapper;
    private final OrderService orderService;

    public List<TenantVenue> venues() {
        return venueMapper.selectList(Wrappers.<TenantVenue>lambdaQuery()
                .eq(TenantVenue::getStatus, "ENABLED").orderByAsc(TenantVenue::getId));
    }

    public TenantVenue saveVenue(TenantVenue venue) {
        if (venue.getId() == null) {
            venue.setTenantId(TenantContext.require());
            venue.setStatus(venue.getStatus() == null ? "ENABLED" : venue.getStatus());
            venueMapper.insert(venue);
        } else {
            venueMapper.updateById(venue);
        }
        return venue;
    }

    public List<Map<String, Object>> slots(Long venueId, LocalDate date) {
        TenantVenue venue = venueMapper.selectById(venueId);
        if (venue == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "场地不存在");
        }
        LocalDate target = date == null ? LocalDate.now() : date;
        ensureSlots(venue, target);
        return slotMapper.selectList(Wrappers.<TenantVenueSlot>lambdaQuery()
                        .eq(TenantVenueSlot::getVenueId, venueId)
                        .eq(TenantVenueSlot::getSlotDate, target)
                        .orderByAsc(TenantVenueSlot::getStartTime))
                .stream().map(slot -> {
                    Map<String, Object> map = new LinkedHashMap<>();
                    map.put("id", slot.getId());
                    map.put("startTime", slot.getStartTime());
                    map.put("endTime", slot.getEndTime());
                    map.put("price", slot.getPrice());
                    map.put("status", slot.getStatus());
                    return map;
                }).collect(Collectors.toList());
    }

    private void ensureSlots(TenantVenue venue, LocalDate date) {
        Long count = slotMapper.selectCount(Wrappers.<TenantVenueSlot>lambdaQuery()
                .eq(TenantVenueSlot::getVenueId, venue.getId())
                .eq(TenantVenueSlot::getSlotDate, date));
        if (count > 0) {
            return;
        }
        int startHour = parseIntHour(venue.getOpenTime(), 8);
        int endHour = parseIntHour(venue.getCloseTime(), 22);
        for (int hour = startHour; hour < endHour; hour++) {
            TenantVenueSlot slot = new TenantVenueSlot();
            slot.setTenantId(venue.getTenantId());
            slot.setVenueId(venue.getId());
            slot.setSlotDate(date);
            slot.setStartTime(String.format("%02d:00", hour));
            slot.setEndTime(String.format("%02d:00", hour + 1));
            boolean peak = hour >= 18;
            slot.setPrice(peak ? venue.getPeakPrice() : venue.getOffpeakPrice());
            slot.setStatus("FREE");
            slotMapper.insert(slot);
        }
    }

    private int parseIntHour(String time, int defaultHour) {
        if (time == null || !time.contains(":")) {
            return defaultHour;
        }
        try {
            return Integer.parseInt(time.substring(0, time.indexOf(':')));
        } catch (Exception e) {
            return defaultHour;
        }
    }

    @Transactional
    public Map<String, Object> book(Long memberId, Long venueId, List<Long> slotIds) {
        TenantMember member = memberMapper.selectById(memberId);
        if (member == null) {
            throw new BizException(ErrorCode.MEMBER_NOT_FOUND);
        }
        if (slotIds == null || slotIds.isEmpty()) {
            throw new BizException(ErrorCode.PARAM_ERROR, "请选择时段");
        }
        List<TenantVenueSlot> slots = slotMapper.selectBatchIds(slotIds);
        if (slots.size() != slotIds.size()) {
            throw new BizException(ErrorCode.NOT_FOUND, "时段不存在");
        }
        slots.sort(Comparator.comparing(TenantVenueSlot::getStartTime));
        for (TenantVenueSlot slot : slots) {
            boolean heldExpired = "HELD".equals(slot.getStatus()) && slot.getHoldExpireAt() != null
                    && slot.getHoldExpireAt().isBefore(LocalDateTime.now());
            if (!"FREE".equals(slot.getStatus()) && !heldExpired) {
                throw new BizException(ErrorCode.PARAM_ERROR, "时段 " + slot.getStartTime() + " 已被占用");
            }
            if (slot.getSlotDate().isBefore(LocalDate.now())) {
                throw new BizException(ErrorCode.PARAM_ERROR, "不能预约过去的时段");
            }
        }
        BigDecimal total = slots.stream().map(TenantVenueSlot::getPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
        TenantVenue venue = venueMapper.selectById(venueId);
        TenantOrder order = orderService.createOrder(member, "VENUE", venueId,
                (venue == null ? "场地预约" : venue.getName()) + " " + slots.get(0).getSlotDate(), total,
                "VENUE" + System.currentTimeMillis(), null);
        for (TenantVenueSlot slot : slots) {
            slot.setStatus("HELD");
            slot.setOrderId(order.getId());
            slot.setMemberId(memberId);
            slot.setHoldExpireAt(LocalDateTime.now().plusMinutes(15));
            slotMapper.updateById(slot);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("orderId", order.getId());
        result.put("orderNo", order.getOrderNo());
        result.put("amount", order.getPayAmount());
        result.put("holdExpireAt", LocalDateTime.now().plusMinutes(15));
        result.put("slots", slots.stream().map(s -> s.getSlotDate() + " " + s.getStartTime() + "-" + s.getEndTime())
                .collect(Collectors.toList()));
        return result;
    }

    @Scheduled(fixedDelay = 60_000)
    public void releaseExpiredSlots() {
        List<com.gymsaas.platform.entity.PlatformTenant> tenants = platformTenantMapper.selectList(
                Wrappers.<com.gymsaas.platform.entity.PlatformTenant>lambdaQuery()
                        .in(com.gymsaas.platform.entity.PlatformTenant::getStatus, "TRIAL", "NORMAL", "CREDIT_HOLD"));
        for (com.gymsaas.platform.entity.PlatformTenant tenant : tenants) {
            try {
                TenantContext.set(tenant.getId());
                releaseForTenant();
            } catch (Exception ignored) {
                // 单个租户失败不影响其他租户
            } finally {
                TenantContext.clear();
            }
        }
    }

    private void releaseForTenant() {
        List<TenantVenueSlot> expired = slotMapper.selectList(Wrappers.<TenantVenueSlot>lambdaQuery()
                .eq(TenantVenueSlot::getStatus, "HELD")
                .lt(TenantVenueSlot::getHoldExpireAt, LocalDateTime.now()));
        for (TenantVenueSlot slot : expired) {
            Long orderId = slot.getOrderId();
            slot.setStatus("FREE");
            slot.setOrderId(null);
            slot.setMemberId(null);
            slot.setHoldExpireAt(null);
            slotMapper.updateById(slot);
            if (orderId != null) {
                try {
                    orderService.close(orderId);
                } catch (Exception ignored) {
                    // 订单可能已支付或关闭
                }
            }
        }
    }

    public Map<String, Object> usageStats(LocalDate date) {
        LocalDate target = date == null ? LocalDate.now() : date;
        List<TenantVenueSlot> slots = slotMapper.selectList(Wrappers.<TenantVenueSlot>lambdaQuery()
                .eq(TenantVenueSlot::getSlotDate, target));
        long booked = slots.stream().filter(s -> "BOOKED".equals(s.getStatus())).count();
        BigDecimal revenue = slots.stream().filter(s -> "BOOKED".equals(s.getStatus()))
                .map(TenantVenueSlot::getPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
        double rate = slots.isEmpty() ? 0 : Math.round(booked * 1000.0 / slots.size()) / 10.0;
        return Map.of("totalSlots", slots.size(), "bookedSlots", booked, "usageRate", rate, "revenue", revenue);
    }
}
