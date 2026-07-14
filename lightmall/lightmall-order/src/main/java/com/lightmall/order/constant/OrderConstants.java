package com.lightmall.order.constant;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * 订单状态常量与流转规则
 *
 * <p>状态定义:
 * <ul>
 *   <li>0 - 待支付</li>
 *   <li>1 - 待发货</li>
 *   <li>2 - 待收货</li>
 *   <li>3 - 已完成</li>
 *   <li>4 - 已关闭</li>
 *   <li>5 - 售后中</li>
 * </ul>
 * </p>
 *
 * <p>合法流转:
 * <pre>
 *   0 待支付  --支付-->   1 待发货
 *   0 待支付  --取消-->   4 已关闭
 *   1 待发货  --发货-->   2 待收货
 *   2 待收货  --收货-->   3 已完成
 *   3 已完成  --售后-->   5 售后中
 * </pre>
 * 4 已关闭 / 5 售后中 为终态。
 * </p>
 */
public final class OrderConstants {

    private OrderConstants() {}

    /** 待支付 */
    public static final int STATUS_UNPAID = 0;
    /** 待发货 */
    public static final int STATUS_UNSHIPPED = 1;
    /** 待收货 */
    public static final int STATUS_UNRECEIVED = 2;
    /** 已完成 */
    public static final int STATUS_FINISHED = 3;
    /** 已关闭 */
    public static final int STATUS_CLOSED = 4;
    /** 售后中 */
    public static final int STATUS_AFTERSALE = 5;

    /** 操作类型:用户 */
    public static final int OPERATE_USER = 1;
    /** 操作类型:商家 */
    public static final int OPERATE_MERCHANT = 2;
    /** 操作类型:系统 */
    public static final int OPERATE_SYSTEM = 3;

    /**
     * 合法状态流转表:fromStatus → 允许的目标状态集合
     */
    public static final Map<Integer, Set<Integer>> TRANSITIONS;

    static {
        Map<Integer, Set<Integer>> map = new HashMap<>();
        // 0 待支付 → 1 待发货(支付) / 4 已关闭(取消/超时)
        map.put(STATUS_UNPAID, Set.of(STATUS_UNSHIPPED, STATUS_CLOSED));
        // 1 待发货 → 2 待收货(发货)
        map.put(STATUS_UNSHIPPED, Set.of(STATUS_UNRECEIVED));
        // 2 待收货 → 3 已完成(收货)
        map.put(STATUS_UNRECEIVED, Set.of(STATUS_FINISHED));
        // 3 已完成 → 5 售后中(售后)
        map.put(STATUS_FINISHED, Set.of(STATUS_AFTERSALE));
        // 4 已关闭 / 5 售后中:终态
        map.put(STATUS_CLOSED, Collections.emptySet());
        map.put(STATUS_AFTERSALE, Collections.emptySet());
        TRANSITIONS = Collections.unmodifiableMap(map);
    }

    /**
     * 状态文案
     */
    public static String statusText(Integer status) {
        if (status == null) return "未知";
        return switch (status) {
            case STATUS_UNPAID -> "待支付";
            case STATUS_UNSHIPPED -> "待发货";
            case STATUS_UNRECEIVED -> "待收货";
            case STATUS_FINISHED -> "已完成";
            case STATUS_CLOSED -> "已关闭";
            case STATUS_AFTERSALE -> "售后中";
            default -> "未知";
        };
    }

    /**
     * 判断 fromStatus → toStatus 是否合法
     */
    public static boolean canTransition(Integer fromStatus, Integer toStatus) {
        Set<Integer> allowed = TRANSITIONS.get(fromStatus);
        return allowed != null && allowed.contains(toStatus);
    }
}
