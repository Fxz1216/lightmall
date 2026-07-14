package com.lightmall.inventory.controller;

import com.lightmall.common.result.Result;
import com.lightmall.inventory.model.dto.StockConfirmDTO;
import com.lightmall.inventory.model.dto.StockDeductDTO;
import com.lightmall.inventory.model.dto.StockRestoreDTO;
import com.lightmall.inventory.model.vo.StockVO;
import com.lightmall.inventory.service.StockConfirmService;
import com.lightmall.inventory.service.StockDeductService;
import com.lightmall.inventory.service.StockQueryService;
import com.lightmall.inventory.service.StockRestoreService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * 库存服务接口
 *
 * <p>主要被 order-service 和 seckill-service 通过 Feign 内部调用,不对外暴露 HTTP 网关。</p>
 *
 * <p>三阶段一致性:
 * <ul>
 *   <li>预扣(deduct):下单时 Redis 原子扣减,占位 30 分钟</li>
 *   <li>确认(confirm):支付成功后 DB 落库</li>
 *   <li>回滚(restore):订单取消/超时未支付,Redis 回滚 + DB 加回</li>
 * </ul>
 * </p>
 */
@Slf4j
@Validated
@RestController
@RequestMapping("/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final StockQueryService stockQueryService;
    private final StockDeductService stockDeductService;
    private final StockRestoreService stockRestoreService;
    private final StockConfirmService stockConfirmService;

    /** 查询库存 */
    @GetMapping("/query/{skuId}")
    public Result<StockVO> query(@PathVariable("skuId") @NotNull(message = "skuId 不能为空") Long skuId) {
        StockVO vo = stockQueryService.query(skuId);
        return Result.success(vo);
    }

    /** 预扣库存(Lua 原子扣减) */
    @PostMapping("/deduct")
    public Result<Boolean> deduct(@RequestBody @Valid StockDeductDTO dto) {
        boolean ok = stockDeductService.deduct(dto);
        return Result.success(ok);
    }

    /** 回滚库存(Redis INCRBY + DB 加回) */
    @PostMapping("/restore")
    public Result<Boolean> restore(@RequestBody @Valid StockRestoreDTO dto) {
        boolean ok = stockRestoreService.restore(dto);
        return Result.success(ok);
    }

    /** 确认扣减(支付成功后 DB 落库) */
    @PostMapping("/confirm")
    public Result<Boolean> confirm(@RequestBody @Valid StockConfirmDTO dto) {
        boolean ok = stockConfirmService.confirm(dto);
        return Result.success(ok);
    }
}
