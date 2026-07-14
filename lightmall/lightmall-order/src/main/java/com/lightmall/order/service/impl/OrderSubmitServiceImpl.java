package com.lightmall.order.service.impl;

import cn.hutool.crypto.SecureUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lightmall.common.exception.BizException;
import com.lightmall.common.id.SnowflakeIdWorker;
import com.lightmall.common.redis.RedisConstants;
import com.lightmall.common.redis.RedisService;
import com.lightmall.common.result.Result;
import com.lightmall.common.result.ResultCode;
import com.lightmall.common.util.JsonUtils;
import com.lightmall.order.constant.OrderConstants;
import com.lightmall.order.feign.CouponFeignClient;
import com.lightmall.order.feign.InventoryFeignClient;
import com.lightmall.order.feign.ProductFeignClient;
import com.lightmall.order.feign.dto.CouponLockDTO;
import com.lightmall.order.feign.dto.StockDeductDTO;
import com.lightmall.order.feign.dto.StockRestoreDTO;
import com.lightmall.order.feign.vo.SkuRealtimeVO;
import com.lightmall.order.feign.vo.UsableCouponVO;
import com.lightmall.order.mapper.CartMapper;
import com.lightmall.order.mapper.TOrderItemMapper;
import com.lightmall.order.mapper.TOrderLogMapper;
import com.lightmall.order.mapper.TOrderMapper;
import com.lightmall.order.model.dto.OrderSubmitDTO;
import com.lightmall.order.model.entity.Cart;
import com.lightmall.order.model.entity.TOrder;
import com.lightmall.order.model.entity.TOrderItem;
import com.lightmall.order.model.entity.TOrderLog;
import com.lightmall.order.model.vo.AddressSnapshotVO;
import com.lightmall.order.model.vo.OrderSubmitVO;
import com.lightmall.order.service.OrderSubmitService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 订单提交服务实现(核心下单链路)
 *
 * <p>下单流程:
 * <ol>
 *   <li>幂等校验:Redis SETNX lm:order:idempotent:{userId}:{cartIdsHash} 30min</li>
 *   <li>参数校验:查购物车归属、Feign 查 SKU 实时价/库存</li>
 *   <li>雪花算法生成 orderId 与 orderNo</li>
 *   <li>计算金额:total = Σ(price×qty),discount(券),freight(固定),pay = total-discount+freight</li>
 *   <li>预扣库存:Feign 调 inventory /deduct(逐个 SKU),失败则补偿已预扣</li>
 *   <li>事务落库:t_order + t_order_item + 锁定优惠券 + 清购物车 + 写 t_order_log</li>
 *   <li>@Async 后置:发站内信、加积分(简化为日志)</li>
 * </ol>
 * </p>
 *
 * <p>异常处理:预扣库存失败或落库异常时,对已预扣库存执行 Feign /restore 补偿,
 * 并删除幂等 key 允许用户重试,保证最终一致。</p>
 *
 * <p>幂等性:相同 cartIds 在 30 分钟内重复提交返回相同 orderNo。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderSubmitServiceImpl implements OrderSubmitService {

    private final CartMapper cartMapper;
    private final TOrderMapper orderMapper;
    private final TOrderItemMapper orderItemMapper;
    private final TOrderLogMapper orderLogMapper;
    private final ProductFeignClient productFeignClient;
    private final CouponFeignClient couponFeignClient;
    private final InventoryFeignClient inventoryFeignClient;
    private final RedisService redisService;
    private final SnowflakeIdWorker snowflakeIdWorker;
    private final OrderAsyncHelper asyncHelper;

    /** 订单号时间格式 */
    private static final DateTimeFormatter ORDER_NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    @Value("${lightmall.order.close-timeout:1800}")
    private long closeTimeout;

    @Value("${lightmall.order.freight-amount:1000}")
    private Integer freightAmount;

    @Value("${lightmall.order.idempotent-ttl:1800}")
    private long idempotentTtl;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderSubmitVO submit(Long userId, OrderSubmitDTO dto) {
        // ---- 0. cartIds 归一化排序,计算幂等 key ----
        List<Long> cartIds = new ArrayList<>(dto.getCartIds());
        Collections.sort(cartIds);
        String cartIdsHash = SecureUtil.md5(cartIds.toString());
        String idempotentKey = RedisConstants.ORDER_IDEMPOTENT + userId + ":" + cartIdsHash;
        String orderNo = generateOrderNo();

        // ---- 1. 幂等:SETNX ----
        Boolean acquired = redisService.setIfAbsent(idempotentKey, orderNo, idempotentTtl, TimeUnit.SECONDS);
        if (Boolean.FALSE.equals(acquired)) {
            // 已存在提交记录,查 DB 验证后返回相同 orderNo
            String existOrderNo = redisService.get(idempotentKey);
            if (existOrderNo != null && !existOrderNo.isBlank()) {
                log.info("[下单幂等] 命中,返回已存在订单 orderNo={}", existOrderNo);
                return loadExistOrder(existOrderNo);
            }
            // 极端情况:key 存在但值为空,视为重复提交
            throw new BizException(ResultCode.DUPLICATE_ORDER);
        }

        // 已预扣库存记录(异常时用于补偿)
        List<StockDeductDTO> deducted = new ArrayList<>();

        try {
            // ---- 2. 查购物车项,校验归属 ----
            List<Cart> carts = cartMapper.selectBatchIds(cartIds);
            if (carts.size() != cartIds.size()) {
                throw new BizException(ResultCode.BAD_REQUEST, "部分购物车项不存在");
            }
            for (Cart c : carts) {
                if (!userId.equals(c.getUserId())) {
                    throw new BizException(ResultCode.BAD_REQUEST, "购物车项不属于当前用户");
                }
            }

            // ---- 3. Feign 查 SKU 实时信息,校验上架+库存 ----
            List<OrderSkuLine> lines = new ArrayList<>(carts.size());
            for (Cart c : carts) {
                SkuRealtimeVO sku = requireSkuRealtime(c.getSkuId());
                if (sku.getStatus() == null || sku.getStatus() != 1) {
                    throw new BizException(ResultCode.PRODUCT_OFF_SHELF, "商品已下架,skuId=" + c.getSkuId());
                }
                if (sku.getStock() == null || sku.getStock() < c.getQuantity()) {
                    throw new BizException(ResultCode.STOCK_INSUFFICIENT, "库存不足,skuId=" + c.getSkuId());
                }
                OrderSkuLine line = new OrderSkuLine();
                line.skuId = c.getSkuId();
                line.price = sku.getPrice();
                line.quantity = c.getQuantity();
                // 从 product-service Feign 获取商品名/规格/图片
                line.spuName = sku.getSpuName() != null ? sku.getSpuName() : "";
                line.skuSpec = sku.getSkuSpec() != null ? sku.getSkuSpec() : "";
                line.skuImage = sku.getSkuImage() != null ? sku.getSkuImage() : "";
                lines.add(line);
            }

            // ---- 4. 生成 orderId ----
            long orderId = snowflakeIdWorker.nextId();

            // ---- 5. 计算金额 ----
            int totalAmount = 0;
            for (OrderSkuLine l : lines) {
                totalAmount += l.price * l.quantity;
            }
            int discountAmount = 0;
            if (dto.getCouponId() != null) {
                discountAmount = resolveDiscount(userId, dto.getCouponId(), totalAmount);
            }
            int payAmount = totalAmount - discountAmount + freightAmount;

            // ---- 6. 预扣库存(Feign),逐个 SKU;失败由外层 catch 统一补偿 ----
            for (OrderSkuLine line : lines) {
                StockDeductDTO dd = new StockDeductDTO();
                dd.setSkuId(line.skuId);
                dd.setQuantity(line.quantity);
                dd.setOrderNo(orderNo);
                Result<Boolean> r;
                try {
                    r = inventoryFeignClient.deduct(dd);
                } catch (Exception e) {
                    log.warn("[下单] 库存服务异常 skuId={}: {}", line.skuId, e.getMessage());
                    throw new BizException(ResultCode.STOCK_INSUFFICIENT, "库存服务异常,skuId=" + line.skuId);
                }
                if (r == null || !r.isSuccess() || !Boolean.TRUE.equals(r.getData())) {
                    throw new BizException(ResultCode.STOCK_INSUFFICIENT, "库存预扣失败,skuId=" + line.skuId);
                }
                deducted.add(dd);
            }

            // ---- 7. 事务落库:t_order ----
            TOrder order = new TOrder();
            order.setId(orderId);
            order.setOrderNo(orderNo);
            order.setUserId(userId);
            order.setStatus(OrderConstants.STATUS_UNPAID);
            order.setTotalAmount(totalAmount);
            order.setDiscountAmount(discountAmount);
            order.setFreightAmount(freightAmount);
            order.setPayAmount(payAmount);
            order.setDeliveryType(1);
            order.setDeliveryFee(freightAmount);
            order.setBuyerRemark(dto.getBuyerRemark());
            // 地址快照(简化:仅 addressId,实际应调 user-service 获取完整地址)
            AddressSnapshotVO addr = new AddressSnapshotVO();
            addr.setAddressId(dto.getAddressId());
            order.setAddressSnapshot(JsonUtils.toJson(addr));
            orderMapper.insert(order);

            // ---- 8. 落 t_order_item ----
            for (OrderSkuLine line : lines) {
                TOrderItem item = new TOrderItem();
                item.setOrderId(orderId);
                item.setOrderNo(orderNo);
                item.setUserId(userId);
                // spuId 未知(realtime 接口未返回),用 skuId 占位
                item.setSpuId(line.skuId);
                item.setSkuId(line.skuId);
                item.setSpuName(line.spuName);
                item.setSkuSpec(line.skuSpec);
                item.setSkuImage(line.skuImage);
                item.setUnitPrice(line.price);
                item.setQuantity(line.quantity);
                item.setTotalPrice(line.price * line.quantity);
                orderItemMapper.insert(item);
            }

            // ---- 9. 锁定优惠券(Feign);失败抛异常 → 事务回滚 + 外层补偿库存 ----
            if (dto.getCouponId() != null) {
                CouponLockDTO lockDTO = new CouponLockDTO();
                lockDTO.setUserCouponId(dto.getCouponId());
                lockDTO.setOrderNo(orderNo);
                Result<Boolean> r;
                try {
                    r = couponFeignClient.lockCoupon(lockDTO);
                } catch (Exception e) {
                    log.warn("[下单] 优惠券服务异常 couponId={}: {}", dto.getCouponId(), e.getMessage());
                    throw new BizException(ResultCode.COUPON_LOCKED, "优惠券服务异常");
                }
                if (r == null || !r.isSuccess() || !Boolean.TRUE.equals(r.getData())) {
                    throw new BizException(ResultCode.COUPON_LOCKED, "优惠券锁定失败");
                }
            }

            // ---- 10. 清购物车 ----
            cartMapper.deleteBatchIds(cartIds);

            // ---- 11. 写 t_order_log(创建日志) ----
            TOrderLog orderLog = new TOrderLog();
            orderLog.setOrderId(orderId);
            orderLog.setUserId(userId);
            orderLog.setFromStatus(null);
            orderLog.setToStatus(OrderConstants.STATUS_UNPAID);
            orderLog.setOperateType(OrderConstants.OPERATE_USER);
            orderLog.setOperatorId(userId);
            orderLog.setRemark("创建订单");
            orderLogMapper.insert(orderLog);

            // ---- 12. 异步后置处理(发站内信/加积分,简化为日志) ----
            asyncHelper.onOrderCreated(orderNo, userId, payAmount);

            // ---- 13. 返回 ----
            LocalDateTime expireTime = (order.getCreateTime() == null ? LocalDateTime.now() : order.getCreateTime())
                    .plusSeconds(closeTimeout);
            OrderSubmitVO vo = new OrderSubmitVO();
            vo.setOrderNo(orderNo);
            vo.setPayAmount(payAmount);
            vo.setExpireTime(expireTime);
            log.info("[下单成功] userId={} orderNo={} total={} discount={} freight={} pay={}",
                    userId, orderNo, totalAmount, discountAmount, freightAmount, payAmount);
            return vo;

        } catch (Exception e) {
            // 补偿已预扣库存(仅 restore 一次,预扣阶段失败不自行补偿)
            rollbackStock(deducted, orderNo);
            // 删除幂等 key,允许用户重试
            redisService.delete(idempotentKey);
            log.warn("[下单失败] userId={} orderNo={} reason={}", userId, orderNo, e.getMessage());
            throw e;
        }
    }

    // ============ 内部工具 ============

    /** 生成订单号:LM + yyyyMMddHHmmss + 6 位雪花序列 */
    private String generateOrderNo() {
        long seq = snowflakeIdWorker.nextId() % 1_000_000L;
        return "LM" + LocalDateTime.now().format(ORDER_NO_FMT) + String.format("%06d", seq);
    }

    /** 查 SKU 实时信息,Feign 失败或数据为空抛业务异常 */
    private SkuRealtimeVO requireSkuRealtime(Long skuId) {
        Result<SkuRealtimeVO> resp = productFeignClient.getSkuRealtime(skuId);
        if (resp == null || !resp.isSuccess() || resp.getData() == null) {
            throw new BizException(ResultCode.NOT_FOUND, "SKU 不存在或商品服务异常,skuId=" + skuId);
        }
        return resp.getData();
    }

    /** 解析优惠券优惠金额:Feign 查可用券,匹配指定 userCouponId */
    private int resolveDiscount(Long userId, Long couponId, int totalAmount) {
        Result<List<UsableCouponVO>> resp;
        try {
            resp = couponFeignClient.getUsableCoupons(totalAmount);
        } catch (Exception e) {
            log.warn("[下单] 查询可用券失败: {}", e.getMessage());
            throw new BizException(ResultCode.COUPON_NOT_AVAILABLE, "优惠券服务异常");
        }
        if (resp == null || !resp.isSuccess() || resp.getData() == null) {
            throw new BizException(ResultCode.COUPON_NOT_AVAILABLE);
        }
        for (UsableCouponVO uc : resp.getData()) {
            if (couponId.equals(uc.getUserCouponId())) {
                return uc.getDiscountAmount() == null ? 0 : uc.getDiscountAmount();
            }
        }
        throw new BizException(ResultCode.COUPON_NOT_AVAILABLE, "优惠券不满足使用条件");
    }

    /** 补偿回滚已预扣库存 */
    private void rollbackStock(List<StockDeductDTO> deducted, String orderNo) {
        if (deducted.isEmpty()) {
            return;
        }
        log.warn("[下单补偿] 回滚已预扣库存 orderNo={} count={}", orderNo, deducted.size());
        for (StockDeductDTO dd : deducted) {
            StockRestoreDTO restore = new StockRestoreDTO();
            restore.setSkuId(dd.getSkuId());
            restore.setQuantity(dd.getQuantity());
            restore.setOrderNo(dd.getOrderNo());
            try {
                Result<Boolean> r = inventoryFeignClient.restore(restore);
                if (r == null || !r.isSuccess() || !Boolean.TRUE.equals(r.getData())) {
                    log.error("[下单补偿] 库存回滚失败 skuId={} quantity={} orderNo={},需人工对账",
                            dd.getSkuId(), dd.getQuantity(), orderNo);
                }
            } catch (Exception ex) {
                log.error("[下单补偿] 库存回滚异常 skuId={} quantity={} orderNo={}: {}",
                        dd.getSkuId(), dd.getQuantity(), orderNo, ex.getMessage());
            }
        }
    }

    /** 重复提交时,从 DB 加载已存在订单返回 */
    private OrderSubmitVO loadExistOrder(String orderNo) {
        TOrder order = orderMapper.selectOne(new LambdaQueryWrapper<TOrder>()
                .eq(TOrder::getOrderNo, orderNo));
        if (order == null) {
            // 幂等 key 存在但订单不存在(极少,上次失败未清理),抛异常让用户重试
            throw new BizException(ResultCode.NOT_FOUND, "订单不存在,请重新提交");
        }
        OrderSubmitVO vo = new OrderSubmitVO();
        vo.setOrderNo(order.getOrderNo());
        vo.setPayAmount(order.getPayAmount());
        vo.setExpireTime((order.getCreateTime() == null ? LocalDateTime.now() : order.getCreateTime())
                .plusSeconds(closeTimeout));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitSeckill(Map<String, Object> params) {
        String orderNo = (String) params.get("orderNo");
        Long skuId = toLong(params.get("skuId"));
        Long userId = toLong(params.get("userId"));
        Integer quantity = toInt(params.get("quantity"));
        Integer seckillPrice = toInt(params.get("seckillPrice"));

        log.info("[秒杀建单] orderNo={} skuId={} userId={} qty={} price={}", orderNo, skuId, userId, quantity, seckillPrice);

        // 幂等:订单号已存在则跳过
        TOrder exist = orderMapper.selectOne(new LambdaQueryWrapper<TOrder>().eq(TOrder::getOrderNo, orderNo));
        if (exist != null) {
            log.info("[秒杀建单] 订单已存在,跳过 orderNo={}", orderNo);
            return;
        }

        // Feign 查 SKU 信息(名称/图片/规格)
        SkuRealtimeVO sku = requireSkuRealtime(skuId);

        // 计算金额(秒杀价即实付,无优惠无运费)
        int totalAmount = seckillPrice * quantity;
        int payAmount = totalAmount;

        // 创建订单
        Long orderId = snowflakeIdWorker.nextId();
        TOrder order = new TOrder();
        order.setId(orderId);
        order.setOrderNo(orderNo);
        order.setUserId(userId);
        order.setStatus(OrderConstants.STATUS_UNPAID);
        order.setTotalAmount(totalAmount);
        order.setDiscountAmount(0);
        order.setFreightAmount(0);
        order.setPayAmount(payAmount);
        AddressSnapshotVO addr = new AddressSnapshotVO();
        order.setAddressSnapshot(JsonUtils.toJson(addr));

        orderMapper.insert(order);

        // 创建订单明细
        TOrderItem item = new TOrderItem();
        item.setOrderId(orderId);
        item.setOrderNo(orderNo);
        item.setUserId(userId);
        item.setSpuId(sku.getSpuId() != null ? sku.getSpuId() : skuId);
        item.setSkuId(skuId);
        item.setSpuName(sku.getSpuName());
        item.setSkuSpec(sku.getSkuSpec());
        item.setSkuImage(sku.getSkuImage());
        item.setUnitPrice(seckillPrice);
        item.setQuantity(quantity);
        item.setTotalPrice(totalAmount);
        orderItemMapper.insert(item);

        // 写订单日志
        TOrderLog orderLog = new TOrderLog();
        orderLog.setOrderId(orderId);
        orderLog.setUserId(userId);
        orderLog.setToStatus(OrderConstants.STATUS_UNPAID);
        orderLog.setOperateType(OrderConstants.OPERATE_USER);
        orderLog.setOperatorId(userId);
        orderLog.setRemark("秒杀订单");
        orderLogMapper.insert(orderLog);

        log.info("[秒杀建单成功] orderNo={} payAmount={}", orderNo, payAmount);
    }

    /** 安全类型转换 */
    private Long toLong(Object o) {
        if (o == null) return null;
        if (o instanceof Long l) return l;
        if (o instanceof Number n) return n.longValue();
        return Long.valueOf(o.toString());
    }

    private Integer toInt(Object o) {
        if (o == null) return null;
        if (o instanceof Integer i) return i;
        if (o instanceof Number n) return n.intValue();
        return Integer.valueOf(o.toString());
    }

    /** 下单商品行(内部临时结构) */
    private static class OrderSkuLine {
        Long skuId;
        Integer price;
        Integer quantity;
        String spuName;
        String skuSpec;
        String skuImage;
    }
}
