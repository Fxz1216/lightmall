package com.lightmall.order.controller;

import com.lightmall.common.context.UserContext;
import com.lightmall.common.result.Result;
import com.lightmall.order.model.dto.CartAddDTO;
import com.lightmall.order.model.dto.CartUpdateDTO;
import com.lightmall.order.model.vo.CartListVO;
import com.lightmall.order.model.vo.CheckoutVO;
import com.lightmall.order.service.CartService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 购物车 Controller
 *
 * <p>对应接口文档第四节:
 * <ul>
 *   <li>4.1 POST /cart/add 加入购物车</li>
 *   <li>4.2 GET /cart/list 购物车列表</li>
 *   <li>4.3 PUT /cart/{id} 修改</li>
 *   <li>4.4 DELETE /cart/{id} 删除</li>
 *   <li>4.5 GET /cart/checkout 结算预览</li>
 * </ul>
 * </p>
 */
@RestController
@RequestMapping("/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    /** 4.1 加入购物车,返回购物车项 ID */
    @PostMapping("/add")
    public Result<Long> add(@Valid @RequestBody CartAddDTO dto) {
        Long userId = UserContext.requireUserId();
        return Result.success(cartService.add(userId, dto));
    }

    /** 4.2 购物车列表(聚合 SKU 实时信息) */
    @GetMapping("/list")
    public Result<CartListVO> list() {
        Long userId = UserContext.requireUserId();
        return Result.success(cartService.list(userId));
    }

    /** 4.3 修改购物车项(数量/选中) */
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody CartUpdateDTO dto) {
        Long userId = UserContext.requireUserId();
        cartService.update(userId, id, dto);
        return Result.success();
    }

    /** 4.4 删除购物车项 */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        Long userId = UserContext.requireUserId();
        cartService.delete(userId, id);
        return Result.success();
    }

    /** 4.5 结算预览(算金额、查可用券) */
    @GetMapping("/checkout")
    public Result<CheckoutVO> checkout(@RequestParam Long addressId,
                                       @RequestParam(required = false) Long couponId,
                                       @RequestParam(required = false) String cartIds) {
        Long userId = UserContext.requireUserId();
        return Result.success(cartService.checkout(userId, addressId, couponId, cartIds));
    }
}
