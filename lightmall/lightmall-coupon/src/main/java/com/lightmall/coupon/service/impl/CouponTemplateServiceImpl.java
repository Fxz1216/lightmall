package com.lightmall.coupon.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lightmall.common.redis.RedisConstants;
import com.lightmall.common.redis.RedisService;
import com.lightmall.coupon.constant.CouponConstants;
import com.lightmall.coupon.mapper.CouponTemplateMapper;
import com.lightmall.coupon.model.entity.CouponTemplate;
import com.lightmall.coupon.model.vo.CouponTemplateVO;
import com.lightmall.coupon.service.CouponTemplateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 优惠券模板服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CouponTemplateServiceImpl implements CouponTemplateService {

    private final CouponTemplateMapper couponTemplateMapper;
    private final RedisService redisService;

    @Override
    public List<CouponTemplateVO> getAvailable() {
        LocalDateTime now = LocalDateTime.now();
        // 查询启用且在有效期内的模板
        List<CouponTemplate> templates = couponTemplateMapper.selectList(
                new LambdaQueryWrapper<CouponTemplate>()
                        .eq(CouponTemplate::getStatus, CouponConstants.TEMPLATE_STATUS_ENABLE)
                        .le(CouponTemplate::getStartTime, now)
                        .ge(CouponTemplate::getEndTime, now)
                        .orderByAsc(CouponTemplate::getEndTime));
        return templates.stream().map(t -> {
            // 剩余库存优先读 Redis(预热值,实时反映领取情况),兜底读 DB
            String stockKey = RedisConstants.COUPON_STOCK + t.getId();
            String stockStr = redisService.get(stockKey);
            int remaining;
            if (stockStr != null) {
                remaining = Integer.parseInt(stockStr);
            } else {
                remaining = t.getTotalQuantity() - (t.getUsedQuantity() == null ? 0 : t.getUsedQuantity());
            }
            return CouponTemplateVO.builder()
                    .id(t.getId())
                    .name(t.getName())
                    .type(t.getType())
                    .discountValue(t.getDiscountValue())
                    .thresholdAmount(t.getThresholdAmount())
                    .remaining(Math.max(remaining, 0))
                    .perLimit(t.getPerLimit())
                    .validDays(t.getValidDays())
                    .startTime(t.getStartTime())
                    .endTime(t.getEndTime())
                    .scopeType(t.getScopeType())
                    .build();
        }).collect(Collectors.toList());
    }
}
