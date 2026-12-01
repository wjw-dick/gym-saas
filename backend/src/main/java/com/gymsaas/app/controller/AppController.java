package com.gymsaas.app.controller;

import com.gymsaas.app.service.AppService;
import com.gymsaas.common.api.R;
import com.gymsaas.tenant.entity.*;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/app")
@RequiredArgsConstructor
public class AppController {

    private final AppService appService;

    public record LoginReq(@NotBlank String tenantCode, @NotBlank String phone,
                           @NotBlank String code, String name) {
    }

    public record WxLoginReq(@NotBlank String tenantCode, @NotBlank String code,
                             String nickname, String avatar) {
    }

    public record MemberCheckinReq(@NotBlank String qrCode, Long storeId) {
    }

    public record BookReq(Long scheduleId) {
    }

    public record CardOrderReq(Long cardTypeId, String clientToken) {
    }

    public record PayReq(String channel) {
    }

    public record PrepayReq(String channel, String openid) {
    }

    public record RefundReq(BigDecimal amount, String reason) {
    }

    public record EvaluateReq(Long scheduleId, Integer score, String content) {
    }

    public record VenueBookReq(List<Long> slotIds) {
    }

    public record ProfileReq(String name, String avatar, String emergencyContact, String emergencyPhone) {
    }

    public record CancelReq(String reason) {
    }

    @PostMapping("/auth/login")
    public R<Map<String, Object>> login(@RequestBody LoginReq req) {
        return R.ok(appService.login(req.tenantCode(), req.phone(), req.code(), req.name()));
    }

    @GetMapping("/auth/sms-code")
    public R<Map<String, Object>> smsCode(@RequestParam String phone) {
        return R.ok(Map.of("mock", true, "code", "123456",
                "message", "演示环境验证码固定为 123456"));
    }

    @PostMapping("/auth/wx-login")
    public R<Map<String, Object>> wxLogin(@RequestBody WxLoginReq req) {
        return R.ok(appService.wxLogin(req.tenantCode(), req.code(), req.nickname(), req.avatar()));
    }

    @PostMapping("/checkin")
    public R<Map<String, Object>> checkin(@RequestBody MemberCheckinReq req) {
        return R.ok(appService.memberCheckin(req.qrCode(), req.storeId()));
    }

    @GetMapping("/home")
    public R<Map<String, Object>> home() {
        return R.ok(appService.home());
    }

    @GetMapping("/schedules")
    public R<Map<String, Object>> schedules(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long storeId) {
        return R.ok(appService.schedules(date, storeId));
    }

    @PostMapping("/bookings")
    public R<Map<String, Object>> book(@RequestBody BookReq req) {
        return R.ok(appService.book(req.scheduleId()));
    }

    @PostMapping("/bookings/{id}/cancel")
    public R<Map<String, Object>> cancel(@PathVariable Long id, @RequestBody(required = false) CancelReq req) {
        return R.ok(appService.cancel(id, req == null ? null : req.reason()));
    }

    @GetMapping("/bookings")
    public R<List<Map<String, Object>>> bookings() {
        return R.ok(appService.myBookings());
    }

    @GetMapping("/cards")
    public R<List<TenantMemberCard>> cards() {
        return R.ok(appService.myCards());
    }

    @GetMapping("/cards/flows")
    public R<List<TenantCardFlow>> cardFlows(@RequestParam(required = false) Long cardId) {
        return R.ok(appService.myCardFlows(cardId));
    }

    @GetMapping("/card-types")
    public R<List<TenantCardType>> cardTypes() {
        return R.ok(appService.cardTypes());
    }

    @GetMapping("/orders")
    public R<List<TenantOrder>> orders() {
        return R.ok(appService.myOrders());
    }

    @PostMapping("/orders")
    public R<TenantOrder> createOrder(@RequestBody CardOrderReq req) {
        return R.ok(appService.createCardOrder(req.cardTypeId(), req.clientToken()));
    }

    @PostMapping("/orders/{id}/prepay")
    public R<Map<String, Object>> prepay(@PathVariable Long id, @RequestBody(required = false) PrepayReq req) {
        return R.ok(appService.prepayOrder(id,
                req == null ? "WECHAT" : req.channel(),
                req == null ? null : req.openid()));
    }

    @PostMapping("/orders/{id}/mock-pay")
    public R<TenantOrder> mockPay(@PathVariable Long id) {
        return R.ok(appService.mockPayOrder(id));
    }

    @PostMapping("/orders/{id}/pay")
    public R<TenantOrder> pay(@PathVariable Long id, @RequestBody(required = false) PayReq req) {
        return R.ok(appService.payOrder(id, req == null ? null : req.channel()));
    }

    @PostMapping("/orders/{id}/refund")
    public R<TenantRefund> refund(@PathVariable Long id, @RequestBody RefundReq req) {
        return R.ok(appService.refundOrder(id, req.amount(), req.reason()));
    }

    @GetMapping("/coupons")
    public R<Map<String, Object>> coupons() {
        return R.ok(Map.of("mine", appService.myCoupons(), "available", appService.availableCoupons()));
    }

    @PostMapping("/coupons/{id}/receive")
    public R<Object> receiveCoupon(@PathVariable Long id) {
        return R.ok(appService.receiveCoupon(id));
    }

    @GetMapping("/messages")
    public R<List<TenantMessage>> messages() {
        return R.ok(appService.messages());
    }

    @PutMapping("/messages/{id}/read")
    public R<Void> readMessage(@PathVariable Long id) {
        appService.readMessage(id);
        return R.ok();
    }

    @GetMapping("/body-tests")
    public R<List<TenantBodyTest>> bodyTests() {
        return R.ok(appService.bodyTests());
    }

    @PostMapping("/evaluations")
    public R<TenantEvaluation> evaluate(@RequestBody EvaluateReq req) {
        return R.ok(appService.evaluate(req.scheduleId(), req.score(), req.content()));
    }

    @GetMapping("/evaluations")
    public R<List<TenantEvaluation>> myEvaluations() {
        return R.ok(appService.myEvaluations());
    }

    @GetMapping("/coaches")
    public R<List<TenantCoach>> coaches() {
        return R.ok(appService.coaches());
    }

    @GetMapping("/profile")
    public R<TenantMember> profile() {
        return R.ok(appService.profile());
    }

    @PutMapping("/profile")
    public R<TenantMember> updateProfile(@RequestBody ProfileReq req) {
        return R.ok(appService.updateProfile(req.name(), req.avatar(),
                req.emergencyContact(), req.emergencyPhone()));
    }

    @GetMapping("/venues")
    public R<List<Map<String, Object>>> venues() {
        return R.ok(appService.venues());
    }

    @GetMapping("/venues/{id}/slots")
    public R<List<Map<String, Object>>> venueSlots(@PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return R.ok(appService.venueSlots(id, date));
    }

    @PostMapping("/venues/{id}/book")
    public R<Map<String, Object>> bookVenue(@PathVariable Long id, @RequestBody VenueBookReq req) {
        return R.ok(appService.bookVenue(id, req.slotIds()));
    }
}
