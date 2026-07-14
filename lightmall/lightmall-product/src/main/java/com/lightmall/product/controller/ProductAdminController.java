package com.lightmall.product.controller;

import com.lightmall.common.result.PageResult;
import com.lightmall.common.result.Result;
import com.lightmall.product.model.entity.Sku;
import com.lightmall.product.model.entity.Spu;
import com.lightmall.product.model.vo.SpuAdminVO;
import com.lightmall.product.service.ProductAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 商品管理 Controller(B 端)
 */
@RestController
@RequestMapping("/admin/product")
@RequiredArgsConstructor
public class ProductAdminController {

    private final ProductAdminService productAdminService;

    /**
     * B 端商品分页列表(含全部状态:草稿/上架/下架)
     *
     * @param page   页码(默认 1)
     * @param size   每页条数(默认 20)
     * @param status 商品状态筛选:0-草稿,1-上架,2-下架;不传查全部
     * @param shopId 店铺 ID 筛选;不传查全部
     */
    @GetMapping("/list")
    public Result<PageResult<SpuAdminVO>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Long shopId) {
        return Result.success(productAdminService.listAdmin(page, size, status, shopId));
    }

    /**
     * 新增商品(SPU)
     */
    @PostMapping
    public Result<Long> addSpu(@RequestBody Spu spu) {
        return Result.success(productAdminService.addSpu(spu));
    }

    /**
     * 新增 SKU
     *
     * <p>为已有 SPU 添加规格/价格/库存。同时更新 SPU 的价格区间。</p>
     */
    @PostMapping("/sku")
    public Result<Long> addSku(@RequestBody Sku sku) {
        return Result.success(productAdminService.addSku(sku));
    }

    /**
     * 修改商品上下架状态
     *
     * @param id     SPU ID
     * @param status 状态:0-草稿,1-上架,2-下架
     */
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        productAdminService.updateSpuStatus(id, status);
        return Result.success();
    }

    /**
     * 修改 SKU 库存
     *
     * @param skuId SKU ID
     * @param stock 新库存数量
     */
    @PutMapping("/sku/{skuId}/stock")
    public Result<Void> updateStock(@PathVariable Long skuId, @RequestParam Integer stock) {
        productAdminService.updateStock(skuId, stock);
        return Result.success();
    }
}
