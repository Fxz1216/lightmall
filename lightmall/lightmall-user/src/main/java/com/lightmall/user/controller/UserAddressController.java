package com.lightmall.user.controller;

import com.lightmall.common.context.UserContext;
import com.lightmall.common.result.Result;
import com.lightmall.user.model.dto.UserAddressDTO;
import com.lightmall.user.model.vo.UserAddressVO;
import com.lightmall.user.service.UserAddressService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 收货地址接口
 *
 * <p>列表 / 详情 / 新增 / 修改 / 删除 / 设默认,均从 UserContext 获取当前用户 ID。</p>
 */
@Slf4j
@RestController
@RequestMapping("/user/address")
@RequiredArgsConstructor
public class UserAddressController {

    private final UserAddressService userAddressService;

    /** 地址列表 */
    @GetMapping
    public Result<List<UserAddressVO>> list() {
        Long userId = UserContext.getUserId();
        List<UserAddressVO> list = userAddressService.list(userId);
        return Result.success(list);
    }

    /** 地址详情 */
    @GetMapping("/{id}")
    public Result<UserAddressVO> getById(@PathVariable Long id) {
        Long userId = UserContext.getUserId();
        UserAddressVO vo = userAddressService.getById(userId, id);
        return Result.success(vo);
    }

    /** 新增地址 */
    @PostMapping
    public Result<Map<String, Long>> add(@Valid @RequestBody UserAddressDTO dto) {
        Long userId = UserContext.getUserId();
        Long id = userAddressService.add(userId, dto);
        Map<String, Long> data = new HashMap<>();
        data.put("id", id);
        return Result.success(data);
    }

    /** 修改地址 */
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody UserAddressDTO dto) {
        Long userId = UserContext.getUserId();
        userAddressService.update(userId, id, dto);
        return Result.success();
    }

    /** 删除地址 */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        Long userId = UserContext.getUserId();
        userAddressService.delete(userId, id);
        return Result.success();
    }

    /** 设为默认地址 */
    @PutMapping("/{id}/default")
    public Result<Void> setDefault(@PathVariable Long id) {
        Long userId = UserContext.getUserId();
        userAddressService.setDefault(userId, id);
        return Result.success();
    }
}
