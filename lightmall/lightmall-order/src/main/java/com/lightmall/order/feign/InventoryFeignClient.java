package com.lightmall.order.feign;

import com.lightmall.common.result.Result;
import com.lightmall.order.feign.dto.StockConfirmDTO;
import com.lightmall.order.feign.dto.StockDeductDTO;
import com.lightmall.order.feign.dto.StockRestoreDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 库存服务 Feign 客户端
 *
 * <p>调用 lightmall-inventory 执行三阶段库存一致性:预扣 → 确认 / 回滚。
 * URL 路径带 /api/v1 前缀。</p>
 */
@FeignClient(name = "lightmall-inventory")
public interface InventoryFeignClient {

    /**
     * 预扣库存(Redis Lua 原子扣减,占位 30 分钟)
     *
     * @param dto 预扣请求
     * @return 是否成功(失败表示库存不足)
     */
    @PostMapping("/api/v1/inventory/deduct")
    Result<Boolean> deduct(@RequestBody StockDeductDTO dto);

    /**
     * 回滚库存(订单取消/超时未支付,Redis 回滚 + DB 加回)
     *
     * @param dto 回滚请求
     * @return 是否成功
     */
    @PostMapping("/api/v1/inventory/restore")
    Result<Boolean> restore(@RequestBody StockRestoreDTO dto);

    /**
     * 确认扣减(支付成功后 DB 落库)
     *
     * @param dto 确认请求
     * @return 是否成功
     */
    @PostMapping("/api/v1/inventory/confirm")
    Result<Boolean> confirm(@RequestBody StockConfirmDTO dto);
}
