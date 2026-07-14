package com.lightmall.order.scheduler;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lightmall.order.mapper.TOrderMapper;
import com.lightmall.order.model.entity.TOrder;
import com.lightmall.order.service.OrderCancelService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 超时未支付订单自动关单调度器
 *
 * <p>每分钟扫描一次,将"待支付且创建时间超过 close-timeout(默认 30 分钟)"的订单
 * 调用 {@link OrderCancelService#systemCancel} 自动关闭,并恢复库存、释放优惠券。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderCloseScheduler {

    private final TOrderMapper orderMapper;
    private final OrderCancelService orderCancelService;

    /** 待支付订单超时时间(秒),与下单 expireTime 对齐 */
    @Value("${lightmall.order.close-timeout:1800}")
    private long closeTimeout;

    /**
     * 每 60 秒扫描一次(fixedDelay:上次执行结束后再等 60 秒)
     */
    @Scheduled(fixedDelay = 60_000L)
    public void closeTimeoutOrders() {
        LocalDateTime deadline = LocalDateTime.now().minusSeconds(closeTimeout);
        List<TOrder> orders = orderMapper.selectList(new LambdaQueryWrapper<TOrder>()
                .eq(TOrder::getStatus, 0)
                .lt(TOrder::getCreateTime, deadline));

        if (orders.isEmpty()) {
            return;
        }

        log.info("[超时关单] 扫描到 {} 笔超时未支付订单,开始关闭", orders.size());
        for (TOrder order : orders) {
            try {
                orderCancelService.systemCancel(order.getOrderNo(), "超时未支付,系统自动关闭");
            } catch (Exception e) {
                log.error("[超时关单] 关单失败 orderNo={}: {}", order.getOrderNo(), e.getMessage());
            }
        }
    }
}
