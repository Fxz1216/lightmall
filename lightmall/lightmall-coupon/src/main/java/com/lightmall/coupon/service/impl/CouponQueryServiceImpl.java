package com.lightmall.coupon.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lightmall.common.result.PageResult;
import com.lightmall.coupon.constant.CouponConstants;
import com.lightmall.coupon.mapper.CouponTemplateMapper;
import com.lightmall.coupon.mapper.UserCouponMapper;
import com.lightmall.coupon.model.entity.CouponTemplate;
import com.lightmall.coupon.model.entity.UserCoupon;
import com.lightmall.coupon.model.vo.UsableCouponVO;
import com.lightmall.coupon.model.vo.UserCouponVO;
import com.lightmall.coupon.service.CouponCalcService;
import com.lightmall.coupon.service.CouponQueryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 优惠券查询服务实现
 *
 * <p>为减少 VO 拼接时的 N+1 查询,先批量查询用户券,再一次性按 templateId 集合批量加载模板
 * 在内存中组装。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CouponQueryServiceImpl implements CouponQueryService {

    private final UserCouponMapper userCouponMapper;
    private final CouponTemplateMapper couponTemplateMapper;
    private final CouponCalcService couponCalcService;

    @Override
    public PageResult<UserCouponVO> myCoupons(Long userId, Integer status, int page, int size) {
        Page<UserCoupon> p = new Page<>(page, size);
        Page<UserCoupon> result = userCouponMapper.selectPage(p,
                new LambdaQueryWrapper<UserCoupon>()
                        .eq(UserCoupon::getUserId, userId)
                        .eq(status != null, UserCoupon::getStatus, status)
                        .orderByDesc(UserCoupon::getCreateTime));
        List<UserCoupon> records = result.getRecords();
        if (records.isEmpty()) {
            return PageResult.empty(result.getCurrent(), result.getSize());
        }

        // 批量加载模板,组装 VO
        Map<Long, CouponTemplate> templateMap = loadTemplates(records);
        List<UserCouponVO> voList = records.stream()
                .map(uc -> toVO(uc, templateMap.get(uc.getTemplateId())))
                .collect(Collectors.toList());
        return PageResult.of(result, voList);
    }

    @Override
    public List<UsableCouponVO> getUsable(Long userId, Integer amount) {
        LocalDateTime now = LocalDateTime.now();
        // 查询未使用且未过期的用户券
        List<UserCoupon> list = userCouponMapper.selectList(
                new LambdaQueryWrapper<UserCoupon>()
                        .eq(UserCoupon::getUserId, userId)
                        .eq(UserCoupon::getStatus, CouponConstants.USER_COUPON_UNUSED)
                        .gt(UserCoupon::getExpireTime, now));
        if (list.isEmpty()) {
            return Collections.emptyList();
        }

        Map<Long, CouponTemplate> templateMap = loadTemplates(list);
        return list.stream().map(uc -> {
            CouponTemplate t = templateMap.get(uc.getTemplateId());
            if (t == null) {
                return null;
            }
            int discount = couponCalcService.calcDiscount(
                    t.getType(), t.getDiscountValue(), t.getThresholdAmount(), amount);
            return UsableCouponVO.builder()
                    .userCouponId(uc.getId())
                    .templateName(t.getName())
                    .type(t.getType())
                    .discountValue(t.getDiscountValue())
                    .thresholdAmount(t.getThresholdAmount())
                    .discountAmount(discount)
                    .discountDesc(CouponCalcService.buildDiscountDesc(
                            t.getType(), t.getDiscountValue(), t.getThresholdAmount()))
                    .build();
        }).filter(java.util.Objects::nonNull).collect(Collectors.toList());
    }

    /** 批量加载模板,返回 templateId -> CouponTemplate 映射 */
    private Map<Long, CouponTemplate> loadTemplates(List<UserCoupon> list) {
        Set<Long> templateIds = list.stream()
                .map(UserCoupon::getTemplateId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());
        if (templateIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<CouponTemplate> templates = couponTemplateMapper.selectBatchIds(templateIds);
        return templates.stream().collect(Collectors.toMap(CouponTemplate::getId, Function.identity()));
    }

    /** 实体转 VO,冗余模板展示字段 */
    private UserCouponVO toVO(UserCoupon uc, CouponTemplate t) {
        UserCouponVO.UserCouponVOBuilder b = UserCouponVO.builder()
                .id(uc.getId())
                .couponCode(uc.getCouponCode())
                .status(uc.getStatus())
                .templateId(uc.getTemplateId())
                .expireTime(uc.getExpireTime())
                .useTime(uc.getUseTime())
                .createTime(uc.getCreateTime());
        if (t != null) {
            b.templateName(t.getName())
                    .type(t.getType())
                    .discountValue(t.getDiscountValue())
                    .thresholdAmount(t.getThresholdAmount())
                    .discountDesc(CouponCalcService.buildDiscountDesc(
                            t.getType(), t.getDiscountValue(), t.getThresholdAmount()));
        }
        return b.build();
    }
}
