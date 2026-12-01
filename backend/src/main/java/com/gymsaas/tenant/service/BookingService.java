package com.gymsaas.tenant.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gymsaas.common.api.BizException;
import com.gymsaas.common.api.ErrorCode;
import com.gymsaas.common.api.PageResult;
import com.gymsaas.common.security.AuthContext;
import com.gymsaas.common.tenant.TenantContext;
import com.gymsaas.tenant.entity.*;
import com.gymsaas.tenant.mapper.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookingService {

    private static final DefaultRedisScript<Long> DECR_SCRIPT = new DefaultRedisScript<>(
            "local v = redis.call('get', KEYS[1]) " +
            "if not v then return -1 end " +
            "if tonumber(v) <= 0 then return 0 end " +
            "redis.call('decr', KEYS[1]) return 1", Long.class);

    private final TenantCourseMapper courseMapper;
    private final TenantScheduleMapper scheduleMapper;
    private final TenantBookingMapper bookingMapper;
    private final TenantCoachMapper coachMapper;
    private final TenantMemberMapper memberMapper;
    private final TenantMemberCardMapper memberCardMapper;
    private final TenantMessageMapper messageMapper;
    private final TenantEvaluationMapper evaluationMapper;
    private final TenantStoreMapper storeMapper;
    private final MemberCardService memberCardService;
    private final TenantSystemService systemService;
    private final StringRedisTemplate redisTemplate;

    // ---------------- 课程 ----------------
    public List<TenantCourse> courses() {
        return courseMapper.selectList(Wrappers.<TenantCourse>lambdaQuery()
                .eq(TenantCourse::getStatus, "ENABLED").orderByDesc(TenantCourse::getId));
    }

    public TenantCourse saveCourse(TenantCourse course) {
        if (course.getId() == null) {
            course.setTenantId(TenantContext.require());
            course.setStatus(course.getStatus() == null ? "ENABLED" : course.getStatus());
            courseMapper.insert(course);
        } else {
            courseMapper.updateById(course);
        }
        return course;
    }

    // ---------------- 排课 ----------------
    public PageResult<TenantSchedule> schedulePage(int page, int size, LocalDate date, Long storeId, String status) {
        Long scope = AuthContext.scopedStoreId();
        Long finalStore = scope != null ? scope : storeId;
        var wrapper = Wrappers.<TenantSchedule>lambdaQuery()
                .eq(finalStore != null, TenantSchedule::getStoreId, finalStore)
                .eq(status != null && !status.isBlank(), TenantSchedule::getStatus, status)
                .orderByAsc(TenantSchedule::getStartTime);
        if (date != null) {
            wrapper.ge(TenantSchedule::getStartTime, date.atStartOfDay())
                    .lt(TenantSchedule::getStartTime, date.plusDays(1).atStartOfDay());
        }
        return PageResult.of(scheduleMapper.selectPage(new Page<>(page, size), wrapper));
    }

    public List<Map<String, Object>> scheduleListForApp(LocalDate date, Long storeId) {
        var wrapper = Wrappers.<TenantSchedule>lambdaQuery()
                .eq(TenantSchedule::getStatus, "PUBLISHED")
                .eq(storeId != null, TenantSchedule::getStoreId, storeId)
                .orderByAsc(TenantSchedule::getStartTime);
        if (date != null) {
            wrapper.ge(TenantSchedule::getStartTime, date.atStartOfDay())
                    .lt(TenantSchedule::getStartTime, date.plusDays(1).atStartOfDay());
        }
        return scheduleMapper.selectList(wrapper).stream().map(this::scheduleMap).collect(Collectors.toList());
    }

    public Map<String, Object> scheduleMap(TenantSchedule schedule) {
        TenantCourse course = courseMapper.selectById(schedule.getCourseId());
        TenantCoach coach = schedule.getCoachId() == null ? null : coachMapper.selectById(schedule.getCoachId());
        TenantStore store = storeMapper.selectById(schedule.getStoreId());
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", schedule.getId());
        map.put("title", schedule.getTitle());
        map.put("courseId", schedule.getCourseId());
        map.put("courseType", course == null ? "GROUP" : course.getCourseType());
        map.put("duration", course == null ? 60 : course.getDuration());
        map.put("consumeTimes", course == null ? 1 : course.getConsumeTimes());
        map.put("startTime", schedule.getStartTime());
        map.put("endTime", schedule.getEndTime());
        map.put("quota", schedule.getQuota());
        map.put("bookedCount", schedule.getBookedCount());
        map.put("remainQuota", Math.max(0, schedule.getQuota() - schedule.getBookedCount()));
        map.put("room", schedule.getRoom());
        map.put("coachId", schedule.getCoachId());
        map.put("coachName", coach == null ? "" : coach.getName());
        map.put("coachAvatar", coach == null ? null : coach.getAvatar());
        map.put("storeId", schedule.getStoreId());
        map.put("storeName", store == null ? "" : store.getName());
        map.put("waitlistEnabled", schedule.getWaitlistEnabled());
        map.put("cancelHours", schedule.getCancelHours());
        map.put("status", schedule.getStatus());
        map.put("cover", course == null ? null : course.getCover());
        map.put("description", course == null ? null : course.getDescription());
        return map;
    }

    @Transactional
    public TenantSchedule saveSchedule(TenantSchedule schedule) {
        if (schedule.getId() == null) {
            schedule.setTenantId(TenantContext.require());
            schedule.setBookedCount(0);
            schedule.setStatus(schedule.getStatus() == null ? "DRAFT" : schedule.getStatus());
            schedule.setWaitlistEnabled(schedule.getWaitlistEnabled() == null ? 1 : schedule.getWaitlistEnabled());
            schedule.setWaitlistLimit(schedule.getWaitlistLimit() == null ? 10 : schedule.getWaitlistLimit());
            schedule.setWaitConfirmMinutes(schedule.getWaitConfirmMinutes() == null ? 15 : schedule.getWaitConfirmMinutes());
            schedule.setCancelHours(schedule.getCancelHours() == null ? 2 : schedule.getCancelHours());
            scheduleMapper.insert(schedule);
        } else {
            scheduleMapper.updateById(schedule);
        }
        return schedule;
    }

    @Transactional
    public TenantSchedule publish(Long id) {
        TenantSchedule schedule = requireSchedule(id);
        schedule.setStatus("PUBLISHED");
        scheduleMapper.updateById(schedule);
        redisTemplate.delete(quotaKey(schedule));
        return schedule;
    }

    @Transactional
    public TenantSchedule cancelSchedule(Long id, String reason) {
        TenantSchedule schedule = requireSchedule(id);
        schedule.setStatus("CANCELLED");
        scheduleMapper.updateById(schedule);
        List<TenantBooking> bookings = bookingMapper.selectList(Wrappers.<TenantBooking>lambdaQuery()
                .eq(TenantBooking::getScheduleId, id)
                .in(TenantBooking::getStatus, "BOOKED", "CONFIRMED", "WAITLIST"));
        for (TenantBooking booking : bookings) {
            booking.setStatus("CANCELLED");
            booking.setCancelReason(reason == null ? "课程停课" : reason);
            bookingMapper.updateById(booking);
            sendMessage(booking.getMemberId(), "课程停课通知",
                    "您预约的课程「" + schedule.getTitle() + "」已停课，名额与课时已释放。", "COURSE_CANCEL");
        }
        redisTemplate.delete(quotaKey(schedule));
        return schedule;
    }

    // ---------------- 预约 ----------------
    @Transactional
    public Map<String, Object> book(Long scheduleId, Long memberId) {
        TenantSchedule schedule = requireSchedule(scheduleId);
        if (!"PUBLISHED".equals(schedule.getStatus())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "课程未发布，暂不可预约");
        }
        if (schedule.getStartTime().isBefore(LocalDateTime.now())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "课程已开始，无法预约");
        }
        TenantMember member = memberMapper.selectById(memberId);
        if (member == null) {
            throw new BizException(ErrorCode.MEMBER_NOT_FOUND);
        }
        if (member.getBookingLimitUntil() != null && member.getBookingLimitUntil().isAfter(LocalDateTime.now())) {
            throw new BizException(ErrorCode.PARAM_ERROR,
                    "因爽约次数超限，暂不可预约，限制至 " + member.getBookingLimitUntil().toLocalDate());
        }
        Long exists = bookingMapper.selectCount(Wrappers.<TenantBooking>lambdaQuery()
                .eq(TenantBooking::getScheduleId, scheduleId)
                .eq(TenantBooking::getMemberId, memberId)
                .in(TenantBooking::getStatus, "BOOKED", "WAITLIST", "CONFIRMED", "CHECKED_IN"));
        if (exists > 0) {
            throw new BizException(ErrorCode.BOOKING_DUPLICATE);
        }
        TenantCourse course = courseMapper.selectById(schedule.getCourseId());
        String courseType = course == null ? "GROUP" : course.getCourseType();
        TenantMemberCard card = memberCardService.selectCard(memberId, "PT".equals(courseType) ? "PT" : "GROUP");

        Long result = tryAcquireQuota(schedule);
        if (result == 0L) {
            if (schedule.getWaitlistEnabled() == null || schedule.getWaitlistEnabled() == 0) {
                throw new BizException(ErrorCode.COURSE_FULL);
            }
            Long waitCount = bookingMapper.selectCount(Wrappers.<TenantBooking>lambdaQuery()
                    .eq(TenantBooking::getScheduleId, scheduleId).eq(TenantBooking::getStatus, "WAITLIST"));
            if (waitCount >= schedule.getWaitlistLimit()) {
                throw new BizException(ErrorCode.WAITLIST_FULL);
            }
            TenantBooking booking = createBooking(schedule, memberId, card.getId(), "WAITLIST", waitCount.intValue() + 1);
            sendMessage(memberId, "已进入候补",
                    "课程「" + schedule.getTitle() + "」已满，您排在第 " + (waitCount + 1) + " 位，有空位将自动通知。", "WAITLIST");
            return bookingMap(booking, schedule, "WAITLIST");
        }

        TenantBooking booking = createBooking(schedule, memberId, card.getId(),
                "PT".equals(courseType) ? "PENDING_COACH" : "BOOKED", null);
        scheduleMapper.update(null, Wrappers.<TenantSchedule>lambdaUpdate()
                .eq(TenantSchedule::getId, scheduleId)
                .setSql("booked_count = booked_count + 1"));
        if ("PT".equals(courseType)) {
            sendMessage(memberId, "私教预约待确认",
                    "您已提交「" + schedule.getTitle() + "」私教预约，等待教练确认，确认后将通知您。", "BOOKING");
        } else {
            sendMessage(memberId, "预约成功",
                    "您已成功预约「" + schedule.getTitle() + "」，上课时间 "
                            + schedule.getStartTime().toString().replace('T', ' ') + "，请提前到店签到。", "BOOKING");
        }
        return bookingMap(booking, schedule, booking.getStatus());
    }

    private Long tryAcquireQuota(TenantSchedule schedule) {
        String key = quotaKey(schedule);
        try {
            redisTemplate.opsForValue().setIfAbsent(key, String.valueOf(schedule.getQuota()), Duration.ofDays(2));
            Long result = redisTemplate.execute(DECR_SCRIPT, List.of(key));
            return result == null ? -1L : result;
        } catch (Exception e) {
            log.warn("Redis 名额扣减失败，降级数据库", e);
            int updated = scheduleMapper.update(null, Wrappers.<TenantSchedule>lambdaUpdate()
                    .eq(TenantSchedule::getId, schedule.getId())
                    .lt(TenantSchedule::getBookedCount, schedule.getQuota())
                    .setSql("booked_count = booked_count + 1"));
            return updated > 0 ? 1L : 0L;
        }
    }

    private TenantBooking createBooking(TenantSchedule schedule, Long memberId, Long cardId,
                                        String status, Integer waitlistNo) {
        TenantBooking booking = new TenantBooking();
        booking.setTenantId(TenantContext.require());
        booking.setScheduleId(schedule.getId());
        booking.setMemberId(memberId);
        booking.setMemberCardId(cardId);
        booking.setBookingType("COURSE");
        booking.setStatus(status);
        booking.setWaitlistNo(waitlistNo);
        booking.setQrCode("BK" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase());
        booking.setCreateType(AuthContext.get() != null && AuthContext.require().isMember() ? "MEMBER" : "STAFF");
        try {
            bookingMapper.insert(booking);
        } catch (DuplicateKeyException e) {
            throw new BizException(ErrorCode.BOOKING_DUPLICATE);
        }
        return booking;
    }

    private Map<String, Object> bookingMap(TenantBooking booking, TenantSchedule schedule, String status) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("bookingId", booking.getId());
        map.put("scheduleId", schedule.getId());
        map.put("title", schedule.getTitle());
        map.put("startTime", schedule.getStartTime());
        map.put("endTime", schedule.getEndTime());
        map.put("status", status);
        map.put("waitlistNo", booking.getWaitlistNo());
        map.put("qrCode", booking.getQrCode());
        map.put("rejectReason", booking.getRejectReason());
        map.put("alternativeTime", booking.getAlternativeTime());
        map.put("confirmedAt", booking.getConfirmedAt());
        return map;
    }

    @Transactional
    public Map<String, Object> cancel(Long bookingId, String reason) {
        TenantBooking booking = requireBooking(bookingId);
        if (!List.of("PENDING_COACH", "BOOKED", "WAITLIST", "CONFIRMED").contains(booking.getStatus())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "当前预约状态不可取消");
        }
        TenantSchedule schedule = requireSchedule(booking.getScheduleId());
        boolean wasWaitlist = "WAITLIST".equals(booking.getStatus());
        boolean pendingCoach = "PENDING_COACH".equals(booking.getStatus());
        if (!wasWaitlist && !pendingCoach) {
            int cancelHours = schedule.getCancelHours() == null ? 2 : schedule.getCancelHours();
            if (LocalDateTime.now().isAfter(schedule.getStartTime().minusHours(cancelHours))) {
                TenantMember member = memberMapper.selectById(booking.getMemberId());
                if (member != null) {
                    member.setNoShowCount((member.getNoShowCount() == null ? 0 : member.getNoShowCount()) + 1);
                    int limit = Integer.parseInt(systemService.param("noShowLimit", "3"));
                    if (member.getNoShowCount() >= limit) {
                        member.setBookingLimitUntil(LocalDateTime.now().plusDays(7));
                    }
                    memberMapper.updateById(member);
                }
            }
        }
        booking.setStatus("CANCELLED");
        booking.setCancelReason(reason == null ? "会员取消" : reason);
        bookingMapper.updateById(booking);

        if (!wasWaitlist) {
            TenantBooking next = bookingMapper.selectOne(Wrappers.<TenantBooking>lambdaQuery()
                    .eq(TenantBooking::getScheduleId, schedule.getId())
                    .eq(TenantBooking::getStatus, "WAITLIST")
                    .orderByAsc(TenantBooking::getCreatedAt).last("limit 1"));
            if (next != null) {
                boolean pt = isPtSchedule(schedule);
                next.setStatus(pt ? "PENDING_COACH" : "BOOKED");
                next.setWaitlistNo(null);
                bookingMapper.updateById(next);
                sendMessage(next.getMemberId(), pt ? "私教候补待确认" : "候补补位成功",
                        pt ? "您已补位「" + schedule.getTitle() + "」私教课，等待教练确认。"
                                : "您已补位成功「" + schedule.getTitle() + "」，请按时到店签到。",
                        "WAITLIST_PROMOTION");
            } else {
                scheduleMapper.update(null, Wrappers.<TenantSchedule>lambdaUpdate()
                        .eq(TenantSchedule::getId, schedule.getId())
                        .gt(TenantSchedule::getBookedCount, 0)
                        .setSql("booked_count = booked_count - 1"));
                releaseQuota(schedule);
            }
        }
        return Map.of("bookingId", bookingId, "status", "CANCELLED");
    }

    @Transactional
    public TenantBooking coachConfirm(Long bookingId) {
        TenantBooking booking = requireBooking(bookingId);
        if (!"PENDING_COACH".equals(booking.getStatus())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "该预约不在待教练确认状态");
        }
        booking.setStatus("CONFIRMED");
        booking.setConfirmedAt(LocalDateTime.now());
        bookingMapper.updateById(booking);
        TenantSchedule schedule = requireSchedule(booking.getScheduleId());
        sendMessage(booking.getMemberId(), "私教预约已确认",
                "教练已确认「" + schedule.getTitle() + "」，上课时间 "
                        + schedule.getStartTime().toString().replace('T', ' ') + "，请提前到店。", "BOOKING_CONFIRM");
        return booking;
    }

    @Transactional
    public TenantBooking coachReject(Long bookingId, String reason, LocalDateTime alternativeTime) {
        TenantBooking booking = requireBooking(bookingId);
        if (!"PENDING_COACH".equals(booking.getStatus())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "该预约不在待教练确认状态");
        }
        booking.setStatus("REJECTED");
        booking.setRejectReason(reason == null || reason.isBlank() ? "教练时间冲突" : reason);
        booking.setAlternativeTime(alternativeTime);
        bookingMapper.updateById(booking);

        TenantSchedule schedule = requireSchedule(booking.getScheduleId());
        TenantBooking next = bookingMapper.selectOne(Wrappers.<TenantBooking>lambdaQuery()
                .eq(TenantBooking::getScheduleId, schedule.getId())
                .eq(TenantBooking::getStatus, "WAITLIST")
                .orderByAsc(TenantBooking::getCreatedAt).last("limit 1"));
        if (next != null) {
            next.setStatus("PENDING_COACH");
            next.setWaitlistNo(null);
            bookingMapper.updateById(next);
            sendMessage(next.getMemberId(), "私教候补待确认",
                    "您已补位「" + schedule.getTitle() + "」私教课，等待教练确认。", "WAITLIST_PROMOTION");
        } else {
            scheduleMapper.update(null, Wrappers.<TenantSchedule>lambdaUpdate()
                    .eq(TenantSchedule::getId, schedule.getId())
                    .gt(TenantSchedule::getBookedCount, 0)
                    .setSql("booked_count = booked_count - 1"));
            releaseQuota(schedule);
        }
        String content = "教练未能确认「" + schedule.getTitle() + "」：" + booking.getRejectReason();
        if (alternativeTime != null) {
            content += "；建议改约 " + alternativeTime.toString().replace('T', ' ');
        }
        sendMessage(booking.getMemberId(), "私教预约被拒绝", content, "BOOKING_REJECT");
        return booking;
    }

    private boolean isPtSchedule(TenantSchedule schedule) {
        TenantCourse course = courseMapper.selectById(schedule.getCourseId());
        return course != null && "PT".equals(course.getCourseType());
    }

    private void releaseQuota(TenantSchedule schedule) {
        try {
            redisTemplate.opsForValue().increment(quotaKey(schedule));
        } catch (Exception e) {
            log.warn("释放 Redis 名额失败", e);
        }
    }

    // ---------------- 签到 ----------------
    @Transactional
    public Map<String, Object> checkin(String qrCode, Long bookingId, Long storeId) {
        TenantBooking booking = bookingId != null ? requireBooking(bookingId)
                : bookingMapper.selectOne(Wrappers.<TenantBooking>lambdaQuery()
                        .eq(TenantBooking::getQrCode, qrCode).last("limit 1"));
        if (booking == null) {
            throw new BizException(ErrorCode.BOOKING_NOT_FOUND);
        }
        if ("CHECKED_IN".equals(booking.getStatus())) {
            return Map.of("bookingId", booking.getId(), "status", "CHECKED_IN", "message", "已签到，无需重复操作");
        }
        if (!List.of("BOOKED", "CONFIRMED").contains(booking.getStatus())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "预约状态不可签到");
        }
        TenantSchedule schedule = requireSchedule(booking.getScheduleId());
        if (storeId != null && !storeId.equals(schedule.getStoreId())) {
            TenantStore store = storeMapper.selectById(schedule.getStoreId());
            throw new BizException(ErrorCode.BOOKING_STORE_MISMATCH,
                    "该预约属于「" + (store == null ? "其他门店" : store.getName()) + "」，请到正确门店签到");
        }
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(schedule.getStartTime().minusMinutes(30)) || now.isAfter(schedule.getEndTime())) {
            throw new BizException(ErrorCode.BOOKING_TIME_WINDOW, "未到签到时间或课程已结束，可在前台补签");
        }
        TenantCourse course = courseMapper.selectById(schedule.getCourseId());
        String courseType = course == null ? "GROUP" : course.getCourseType();
        memberCardService.consumeForBooking(booking.getMemberId(), "PT".equals(courseType) ? "PT" : "GROUP",
                booking.getQrCode());
        booking.setStatus("CHECKED_IN");
        booking.setCheckedInAt(now);
        bookingMapper.updateById(booking);
        sendMessage(booking.getMemberId(), "签到成功",
                "您已签到「" + schedule.getTitle() + "」，祝训练愉快。", "CHECKIN");
        return Map.of("bookingId", booking.getId(), "status", "CHECKED_IN", "checkedInAt", now);
    }

    @Transactional
    public TenantBooking manualCheckin(Long bookingId, String reason) {
        TenantBooking booking = requireBooking(bookingId);
        if ("CHECKED_IN".equals(booking.getStatus())) {
            return booking;
        }
        TenantSchedule schedule = requireSchedule(booking.getScheduleId());
        TenantCourse course = courseMapper.selectById(schedule.getCourseId());
        memberCardService.consumeForBooking(booking.getMemberId(),
                course != null && "PT".equals(course.getCourseType()) ? "PT" : "GROUP", "MANUAL-" + booking.getId());
        booking.setStatus("CHECKED_IN");
        booking.setCheckedInAt(LocalDateTime.now());
        booking.setCancelReason(reason == null ? null : "前台补签：" + reason);
        bookingMapper.updateById(booking);
        return booking;
    }

    @Transactional
    public TenantBooking markNoShow(Long bookingId) {
        TenantBooking booking = requireBooking(bookingId);
        if (!"BOOKED".equals(booking.getStatus()) && !"CONFIRMED".equals(booking.getStatus())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "当前预约状态不可标记爽约");
        }
        booking.setStatus("NO_SHOW");
        bookingMapper.updateById(booking);
        TenantMember member = memberMapper.selectById(booking.getMemberId());
        if (member != null) {
            member.setNoShowCount((member.getNoShowCount() == null ? 0 : member.getNoShowCount()) + 1);
            int limit = Integer.parseInt(systemService.param("noShowLimit", "3"));
            if (member.getNoShowCount() >= limit) {
                member.setBookingLimitUntil(LocalDateTime.now().plusDays(7));
            }
            memberMapper.updateById(member);
        }
        return booking;
    }

    // ---------------- 查询 / 评价 / 统计 ----------------
    public PageResult<Map<String, Object>> bookingPage(int page, int size, Long scheduleId, String status,
                                                       LocalDate date) {
        var wrapper = Wrappers.<TenantBooking>lambdaQuery()
                .eq(scheduleId != null, TenantBooking::getScheduleId, scheduleId)
                .eq(status != null && !status.isBlank(), TenantBooking::getStatus, status)
                .orderByDesc(TenantBooking::getId);
        if (date != null) {
            List<Long> scheduleIds = scheduleMapper.selectList(Wrappers.<TenantSchedule>lambdaQuery()
                            .ge(TenantSchedule::getStartTime, date.atStartOfDay())
                            .lt(TenantSchedule::getStartTime, date.plusDays(1).atStartOfDay()))
                    .stream().map(TenantSchedule::getId).collect(Collectors.toList());
            if (scheduleIds.isEmpty()) {
                return PageResult.of(0, List.of());
            }
            wrapper.in(TenantBooking::getScheduleId, scheduleIds);
        }
        Page<TenantBooking> result = bookingMapper.selectPage(new Page<>(page, size), wrapper);
        List<Map<String, Object>> records = result.getRecords().stream().map(booking -> {
            TenantMember member = memberMapper.selectById(booking.getMemberId());
            TenantSchedule schedule = scheduleMapper.selectById(booking.getScheduleId());
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", booking.getId());
            map.put("scheduleId", booking.getScheduleId());
            map.put("memberId", booking.getMemberId());
            map.put("memberName", member == null ? "" : member.getName());
            map.put("phoneMask", member == null ? "" : member.getPhoneMask());
            map.put("courseTitle", schedule == null ? "" : schedule.getTitle());
            map.put("startTime", schedule == null ? null : schedule.getStartTime());
            map.put("status", booking.getStatus());
            map.put("qrCode", booking.getQrCode());
            map.put("checkedInAt", booking.getCheckedInAt());
            map.put("createdAt", booking.getCreatedAt());
            map.put("rejectReason", booking.getRejectReason());
            map.put("alternativeTime", booking.getAlternativeTime());
            return map;
        }).collect(Collectors.toList());
        return PageResult.of(result.getTotal(), records);
    }

    public List<Map<String, Object>> myBookings(Long memberId) {
        return bookingMapper.selectList(Wrappers.<TenantBooking>lambdaQuery()
                        .eq(TenantBooking::getMemberId, memberId)
                        .orderByDesc(TenantBooking::getId).last("limit 50"))
                .stream().map(booking -> {
                    TenantSchedule schedule = scheduleMapper.selectById(booking.getScheduleId());
                    Map<String, Object> map = new LinkedHashMap<>();
                    map.put("bookingId", booking.getId());
                    map.put("status", booking.getStatus());
                    map.put("qrCode", booking.getQrCode());
                    map.put("waitlistNo", booking.getWaitlistNo());
                    map.put("rejectReason", booking.getRejectReason());
                    map.put("alternativeTime", booking.getAlternativeTime());
                    map.put("confirmedAt", booking.getConfirmedAt());
                    if (schedule != null) {
                        map.putAll(scheduleMap(schedule));
                        map.put("bookingId", booking.getId());
                        map.put("status", booking.getStatus());
                        map.put("qrCode", booking.getQrCode());
                    }
                    return map;
                }).collect(Collectors.toList());
    }

    public TenantEvaluation evaluate(Long memberId, Long scheduleId, Integer score, String content) {
        TenantEvaluation exists = evaluationMapper.selectOne(Wrappers.<TenantEvaluation>lambdaQuery()
                .eq(TenantEvaluation::getMemberId, memberId)
                .eq(TenantEvaluation::getScheduleId, scheduleId).last("limit 1"));
        if (exists != null) {
            throw new BizException(ErrorCode.PARAM_ERROR, "该课程已评价");
        }
        TenantSchedule schedule = requireSchedule(scheduleId);
        TenantEvaluation evaluation = new TenantEvaluation();
        evaluation.setTenantId(TenantContext.require());
        evaluation.setMemberId(memberId);
        evaluation.setScheduleId(scheduleId);
        evaluation.setCoachId(schedule.getCoachId());
        evaluation.setScore(score == null ? 5 : score);
        evaluation.setContent(content);
        evaluationMapper.insert(evaluation);
        return evaluation;
    }

    public List<TenantEvaluation> evaluations(Long scheduleId) {
        return evaluationMapper.selectList(Wrappers.<TenantEvaluation>lambdaQuery()
                .eq(scheduleId != null, TenantEvaluation::getScheduleId, scheduleId)
                .orderByDesc(TenantEvaluation::getId));
    }

    public Map<String, Object> attendanceStats(LocalDate date) {
        LocalDate target = date == null ? LocalDate.now() : date;
        List<TenantSchedule> schedules = scheduleMapper.selectList(Wrappers.<TenantSchedule>lambdaQuery()
                .ge(TenantSchedule::getStartTime, target.atStartOfDay())
                .lt(TenantSchedule::getStartTime, target.plusDays(1).atStartOfDay()));
        if (schedules.isEmpty()) {
            return Map.of("booked", 0, "checkedIn", 0, "cancelled", 0, "noShow", 0, "attendanceRate", 0);
        }
        List<Long> ids = schedules.stream().map(TenantSchedule::getId).collect(Collectors.toList());
        List<TenantBooking> bookings = bookingMapper.selectList(Wrappers.<TenantBooking>lambdaQuery()
                .in(TenantBooking::getScheduleId, ids));
        long checkedIn = bookings.stream().filter(b -> "CHECKED_IN".equals(b.getStatus())).count();
        long cancelled = bookings.stream().filter(b -> "CANCELLED".equals(b.getStatus())).count();
        long noShow = bookings.stream().filter(b -> "NO_SHOW".equals(b.getStatus())).count();
        long effective = bookings.stream()
                .filter(b -> !"WAITLIST".equals(b.getStatus()) && !"CANCELLED".equals(b.getStatus())).count();
        double rate = effective == 0 ? 0 : Math.round(checkedIn * 1000.0 / effective) / 10.0;
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("booked", effective);
        result.put("checkedIn", checkedIn);
        result.put("cancelled", cancelled);
        result.put("noShow", noShow);
        result.put("attendanceRate", rate);
        return result;
    }

    private TenantSchedule requireSchedule(Long id) {
        TenantSchedule schedule = scheduleMapper.selectById(id);
        if (schedule == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "课程不存在");
        }
        return schedule;
    }

    private TenantBooking requireBooking(Long id) {
        TenantBooking booking = bookingMapper.selectById(id);
        if (booking == null) {
            throw new BizException(ErrorCode.BOOKING_NOT_FOUND);
        }
        return booking;
    }

    private void sendMessage(Long memberId, String title, String content, String bizType) {
        TenantMessage message = new TenantMessage();
        message.setTenantId(TenantContext.require());
        message.setMemberId(memberId);
        message.setTitle(title);
        message.setContent(content);
        message.setMsgType("BUSINESS");
        message.setBizType(bizType);
        message.setReadFlag(0);
        messageMapper.insert(message);
    }

    private String quotaKey(TenantSchedule schedule) {
        long startEpoch = schedule.getStartTime() == null ? 0
                : schedule.getStartTime().atZone(java.time.ZoneId.systemDefault()).toEpochSecond();
        return "tenant:" + TenantContext.require() + ":course:" + schedule.getId() + ":" + startEpoch + ":quota";
    }
}
