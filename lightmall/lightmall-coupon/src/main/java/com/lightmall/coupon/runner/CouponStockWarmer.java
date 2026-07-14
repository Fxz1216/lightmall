package com.lightmall.coupon.runner;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lightmall.common.redis.RedisConstants;
import com.lightmall.common.redis.RedisService;
import com.lightmall.coupon.constant.CouponConstants;
import com.lightmall.coupon.mapper.CouponTemplateMapper;
import com.lightmall.coupon.model.entity.CouponTemplate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 优惠券库存预热器
 *
 * <p>服务启动时将所有「启用且在有效期内」的优惠券模板剩余库存同步到 Redis
 * (lm:coupon:stock:{templateId} = total_quantity - used_quantity),
 * 使领券流程可通过 Lua 脚本原子扣减,避免超发。</p>
 *
 * <p>remaining < 0 时按 0 处理;remaining = 0 也写入(领券时 Lua 返回 -1 提示售罄)。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CouponStockWarmer implements ApplicationRunner {

    private final CouponTemplateMapper couponTemplateMapper;
    private final RedisService redisService;

    @Override
    public void run(ApplicationArguments args) {
        LocalDateTime now = LocalDateTime.now();
        // 查询启用且在有效期内的模板
        List<CouponTemplate> templates = couponTemplateMapper.selectList(
                new LambdaQueryWrapper<CouponTemplate>()
                        .eq(CouponTemplate::getStatus, CouponConstants.TEMPLATE_STATUS_ENABLE)
                        .le(CouponTemplate::getStartTime, now)
                        .ge(CouponTemplate::getEndTime, now));
        if (templates.isEmpty()) {
            log.info("[StockWarmer] 当前无可领券模板,跳过预热");
            return;
        }
        for (CouponTemplate t : templates) {
            int remaining = t.getTotalQuantity() - (t.getUsedQuantity() == null ? 0 : t.getUsedQuantity());
            if (remaining < 0) {
                remaining = 0;
            }
            String stockKey = RedisConstants.COUPON_STOCK + t.getId();
            redisService.set(stockKey, String.valueOf(remaining));
            log.info("[StockWarmer] 预热模板库存 templateId={} remaining={}", t.getId(), remaining);
        }
        log.info("[StockWarmer] 优惠券库存预热完成,共 {} 个模板", templates.size());
    }
}
