package com.gymsaas.common.api;

import lombok.Getter;

@Getter
public enum ErrorCode {
    SUCCESS(0, "OK"),
    SYSTEM_ERROR(10000, "系统繁忙，请稍后重试"),
    UNAUTHORIZED(10001, "未登录或登录已失效"),
    FORBIDDEN(10003, "无权限访问"),
    PARAM_ERROR(10004, "参数不正确"),
    NOT_FOUND(10005, "数据不存在"),

    TENANT_DISABLED(10101, "租户已停用"),
    TENANT_EXPIRED(10102, "租户已到期"),
    TENANT_READONLY(10103, "租户欠费，仅可查询"),
    QUOTA_EXCEEDED(10104, "配额已超限，请升级套餐"),

    MEMBER_NOT_FOUND(20001, "会员不存在"),
    CARD_NOT_AVAILABLE(20002, "没有可用会员卡"),
    CARD_EXPIRED(20003, "会员卡已过期"),
    CARD_NO_TIMES(20004, "会员卡次数不足"),
    CARD_NO_LESSONS(20005, "私教课时不足"),
    CARD_FROZEN(20006, "会员卡已冻结"),

    COURSE_FULL(30001, "课程名额已满"),
    BOOKING_DUPLICATE(30002, "请勿重复预约"),
    BOOKING_NOT_FOUND(30003, "预约单不存在"),
    BOOKING_CHECKED_IN(30004, "已签到，无需重复操作"),
    BOOKING_STORE_MISMATCH(30005, "预约与签到门店不一致"),
    BOOKING_TIME_WINDOW(30006, "不在签到时段内"),
    BOOKING_CANCEL_LIMIT(30007, "已超过可取消时间"),
    WAITLIST_FULL(30008, "候补队列已满"),

    ORDER_NOT_FOUND(40001, "订单不存在"),
    ORDER_STATUS_ERROR(40002, "订单状态不允许该操作"),
    REFUND_EXCEED(40003, "退款金额不能大于实付金额"),
    REFUND_APPROVAL_REQUIRED(40004, "退款金额超过阈值，需审批"),
    PAYMENT_NOT_CONFIGURED(40005, "支付渠道未配置"),
    PAYMENT_MOCK_DISABLED(40006, "当前环境未开启模拟支付"),
    PAYMENT_NOTIFY_INVALID(40007, "支付回调无效"),
    PAYMENT_AMOUNT_MISMATCH(40008, "支付金额与订单不一致"),
    PAYMENT_VERIFY_FAILED(40009, "支付验签失败"),

    TENANT_CODE_ERROR(50001, "租户编码不正确"),
    LOGIN_FAILED(50002, "账号或密码不正确"),
    ACCOUNT_DISABLED(50003, "账号已停用");

    private final int code;
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
