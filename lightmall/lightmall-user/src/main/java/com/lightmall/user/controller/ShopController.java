package com.lightmall.user.controller;

import com.lightmall.common.result.PageResult;
import com.lightmall.common.result.Result;
import com.lightmall.user.model.dto.StatusDTO;
import com.lightmall.user.model.vo.ShopVO;
import com.lightmall.user.service.ShopService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端商家管理接口
 *
 * <p>商家分页列表 / 状态修改。</p>
 */
@Slf4j
@RestController
@RequestMapping("/admin/shops")
@RequiredArgsConstructor
public class ShopController {

    private final ShopService shopService;

    /** 商家分页列表 */
    @GetMapping
    public Result<PageResult<ShopVO>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size) {
        return Result.success(shopService.pageList(page, size));
    }

    /** 修改商家状态(0-关闭 1-营业 2-违规冻结) */
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody StatusDTO dto) {
        shopService.updateStatus(id, dto.getStatus());
        return Result.success();
    }
}
