package com.lightmall.common.result;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 统一状态码定义
 *
 * <p>对应接口文档 1.3 节状态码</p>
 */
@Getter
@AllArgsConstructor
public enum ResultCode {

    /* ============ 通用 ============ */
    SUCCESS(200, "success"),
    BAD_REQUEST(400, "请求参数错误"),
    UNAUTHORIZED(401, "未认证或Token已过期"),
    FORBIDDEN(403, "无权限访问"),
    NOT_FOUND(404, "资源不存在"),
    CONFLICT(409, "业务冲突"),
    TOO_MANY_REQUESTS(429, "请求过于频繁,请稍后再试"),
    INTERNAL_ERROR(500, "服务器内部错误"),

    /* ============ 业务错误 1000+ ============ */
    STOCK_INSUFFICIENT(1001, "库存不足"),
    COUPON_EXPIRED(1002, "优惠券已过期"),
    SECKILL_NOT_START(1003, "秒杀活动未开始"),
    ORDER_CLOSED(1004, "订单已关闭"),
    PAY_FAILED(1005, "支付失败"),
    DUPLICATE_ORDER(1006, "重复下单,请勿重复提交"),
    SECKILL_SOLD_OUT(1007, "秒杀已售罄"),
    COUPON_LIMIT(1008, "优惠券已达领取上限"),
    ADDRESS_INVALID(1009, "收货地址不合法"),
    USER_BANNED(1010, "账号已被禁用"),
    SMS_CODE_INVALID(1011, "短信验证码错误或已过期"),
    SMS_CODE_TOO_FREQUENT(1012, "验证码发送过于频繁"),
    USER_NOT_FOUND(1013, "用户不存在"),
    PASSWORD_WRONG(1014, "密码错误"),
    PHONE_ALREADY_REGISTERED(1015, "手机号已注册"),
    SECKILL_PATH_INVALID(1016, "秒杀链接无效或已过期"),
    SECKILL_REPEAT(1017, "请勿重复参与该秒杀活动"),
    COUPON_NOT_AVAILABLE(1018, "优惠券不可用"),
    COUPON_LOCKED(1019, "优惠券已被锁定"),
    ORDER_STATUS_NOT_ALLOW(1020, "订单当前状态不允许此操作"),
    PRODUCT_OFF_SHELF(1021, "商品已下架"),
    SIGN_INVALID(1022, "请求签名校验失败"),
    NONCE_REPLAY(1023, "请求已过期或重复提交");

    private final Integer code;
    private final String message;
}
