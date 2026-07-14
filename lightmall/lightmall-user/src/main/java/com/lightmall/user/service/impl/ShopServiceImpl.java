package com.lightmall.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lightmall.common.exception.BizException;
import com.lightmall.common.result.PageResult;
import com.lightmall.common.result.ResultCode;
import com.lightmall.user.mapper.ShopMapper;
import com.lightmall.user.mapper.UserMapper;
import com.lightmall.user.model.entity.Shop;
import com.lightmall.user.model.entity.User;
import com.lightmall.user.model.vo.ShopVO;
import com.lightmall.user.service.ShopService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 管理端商家服务实现
 *
 * <p>分页查询 shop 表后,批量查 user 表取 nickname 填充 ownerName(避免在 Service 层写 JOIN SQL)。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ShopServiceImpl implements ShopService {

    private final ShopMapper shopMapper;
    private final UserMapper userMapper;

    @Override
    public PageResult<ShopVO> pageList(Integer page, Integer size) {
        Page<Shop> p = new Page<>(page, size);
        LambdaQueryWrapper<Shop> wrapper = new LambdaQueryWrapper<Shop>()
                .orderByDesc(Shop::getCreateTime);
        Page<Shop> result = shopMapper.selectPage(p, wrapper);

        List<Shop> shops = result.getRecords();
        if (CollectionUtils.isEmpty(shops)) {
            return PageResult.of(result, Collections.emptyList());
        }

        // 批量查 user 表取 nickname,填充 ownerName
        Set<Long> ownerIds = shops.stream()
                .map(Shop::getOwnerId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, String> ownerNameMap = ownerIds.isEmpty()
                ? Collections.emptyMap()
                : userMapper.selectList(new LambdaQueryWrapper<User>()
                        .in(User::getId, ownerIds))
                        .stream()
                        .collect(Collectors.toMap(User::getId,
                                u -> u.getNickname() == null ? "" : u.getNickname(),
                                (a, b) -> a));

        List<ShopVO> records = shops.stream()
                .map(shop -> toVO(shop, ownerNameMap.get(shop.getOwnerId())))
                .collect(Collectors.toList());
        return PageResult.of(result, records);
    }

    @Override
    public void updateStatus(Long id, Integer status) {
        Shop shop = shopMapper.selectById(id);
        if (shop == null) {
            throw new BizException(ResultCode.NOT_FOUND, "商家不存在");
        }
        shopMapper.update(null, new LambdaUpdateWrapper<Shop>()
                .eq(Shop::getId, id)
                .set(Shop::getStatus, status));
        log.info("[ADMIN-SHOP] 修改商家状态 id={} status={}", id, status);
    }

    private ShopVO toVO(Shop shop, String ownerName) {
        return ShopVO.builder()
                .id(shop.getId())
                .name(shop.getName())
                .phone(shop.getPhone())
                .ownerName(ownerName)
                .level(shop.getLevel())
                .totalSales(shop.getTotalSales())
                .status(shop.getStatus())
                .build();
    }
}
