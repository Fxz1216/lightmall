package com.lightmall.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lightmall.common.exception.BizException;
import com.lightmall.user.mapper.UserAddressMapper;
import com.lightmall.user.model.dto.UserAddressDTO;
import com.lightmall.user.model.entity.UserAddress;
import com.lightmall.user.model.vo.UserAddressVO;
import com.lightmall.user.service.UserAddressService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 收货地址服务实现
 *
 * <p>查询按 isDefault 倒序、updateTime 倒序;新增/设默认时事务内先清除其他默认地址;
 * 修改/删除/查询均需校验地址归属,不属于当前用户抛 1008。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserAddressServiceImpl implements UserAddressService {

    private final UserAddressMapper userAddressMapper;

    @Override
    public List<UserAddressVO> list(Long userId) {
        List<UserAddress> list = userAddressMapper.selectList(
                new LambdaQueryWrapper<UserAddress>()
                        .eq(UserAddress::getUserId, userId)
                        .orderByDesc(UserAddress::getIsDefault)
                        .orderByDesc(UserAddress::getUpdateTime));
        return list.stream().map(this::toVO).collect(Collectors.toList());
    }

    @Override
    public UserAddressVO getById(Long userId, Long id) {
        UserAddress addr = userAddressMapper.selectById(id);
        if (addr == null || !userId.equals(addr.getUserId())) {
            throw new BizException(1008, "无权操作该地址");
        }
        return toVO(addr);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long add(Long userId, UserAddressDTO dto) {
        // 若设为默认,先将该用户其他地址 isDefault 置 0
        if (Boolean.TRUE.equals(dto.getIsDefault())) {
            userAddressMapper.update(null, new LambdaUpdateWrapper<UserAddress>()
                    .eq(UserAddress::getUserId, userId)
                    .set(UserAddress::getIsDefault, 0));
        }
        UserAddress addr = new UserAddress();
        addr.setUserId(userId);
        addr.setReceiverName(dto.getReceiverName());
        addr.setReceiverPhone(dto.getReceiverPhone());
        addr.setProvince(dto.getProvince());
        addr.setCity(dto.getCity());
        addr.setDistrict(dto.getDistrict());
        addr.setDetailAddress(dto.getDetailAddress());
        addr.setPostalCode(dto.getPostalCode());
        addr.setIsDefault(Boolean.TRUE.equals(dto.getIsDefault()) ? 1 : 0);
        userAddressMapper.insert(addr);
        log.info("[ADDRESS] 新增收货地址 userId={} addrId={}", userId, addr.getId());
        return addr.getId();
    }

    @Override
    public void update(Long userId, Long id, UserAddressDTO dto) {
        UserAddress addr = userAddressMapper.selectById(id);
        if (addr == null || !userId.equals(addr.getUserId())) {
            throw new BizException(1008, "无权操作该地址");
        }
        LambdaUpdateWrapper<UserAddress> wrapper = new LambdaUpdateWrapper<UserAddress>()
                .eq(UserAddress::getId, id)
                .eq(UserAddress::getUserId, userId)
                .set(UserAddress::getReceiverName, dto.getReceiverName())
                .set(UserAddress::getReceiverPhone, dto.getReceiverPhone())
                .set(UserAddress::getProvince, dto.getProvince())
                .set(UserAddress::getCity, dto.getCity())
                .set(UserAddress::getDistrict, dto.getDistrict())
                .set(UserAddress::getDetailAddress, dto.getDetailAddress())
                .set(UserAddress::getPostalCode, dto.getPostalCode());
        if (dto.getIsDefault() != null) {
            wrapper.set(UserAddress::getIsDefault, Boolean.TRUE.equals(dto.getIsDefault()) ? 1 : 0);
        }
        userAddressMapper.update(null, wrapper);
        log.info("[ADDRESS] 修改收货地址 userId={} addrId={}", userId, id);
    }

    @Override
    public void delete(Long userId, Long id) {
        UserAddress addr = userAddressMapper.selectById(id);
        if (addr == null || !userId.equals(addr.getUserId())) {
            throw new BizException(1008, "无权操作该地址");
        }
        userAddressMapper.deleteById(id);
        log.info("[ADDRESS] 删除收货地址 userId={} addrId={}", userId, id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setDefault(Long userId, Long id) {
        // 先校验归属
        UserAddress addr = userAddressMapper.selectById(id);
        if (addr == null || !userId.equals(addr.getUserId())) {
            throw new BizException(1008, "无权操作该地址");
        }
        // 该用户所有地址 isDefault=0
        userAddressMapper.update(null, new LambdaUpdateWrapper<UserAddress>()
                .eq(UserAddress::getUserId, userId)
                .set(UserAddress::getIsDefault, 0));
        // 指定地址 isDefault=1
        userAddressMapper.update(null, new LambdaUpdateWrapper<UserAddress>()
                .eq(UserAddress::getId, id)
                .eq(UserAddress::getUserId, userId)
                .set(UserAddress::getIsDefault, 1));
        log.info("[ADDRESS] 设置默认地址 userId={} addrId={}", userId, id);
    }

    /** 实体转 VO,拼接完整地址: 省+市+区+详细地址 */
    private UserAddressVO toVO(UserAddress addr) {
        String fullAddress = addr.getProvince() + addr.getCity() + addr.getDistrict() + addr.getDetailAddress();
        return UserAddressVO.builder()
                .id(addr.getId())
                .receiverName(addr.getReceiverName())
                .receiverPhone(addr.getReceiverPhone())
                .province(addr.getProvince())
                .city(addr.getCity())
                .district(addr.getDistrict())
                .detailAddress(addr.getDetailAddress())
                .postalCode(addr.getPostalCode())
                .isDefault(addr.getIsDefault())
                .fullAddress(fullAddress)
                .build();
    }
}
