package com.lightmall.user.service;

import com.lightmall.user.model.dto.UserAddressDTO;
import com.lightmall.user.model.vo.UserAddressVO;

import java.util.List;

/**
 * 收货地址服务
 */
public interface UserAddressService {

    /** 查询用户所有收货地址(默认地址排前) */
    List<UserAddressVO> list(Long userId);

    /** 查询单个地址详情(需校验归属) */
    UserAddressVO getById(Long userId, Long id);

    /** 新增地址,返回地址 ID */
    Long add(Long userId, UserAddressDTO dto);

    /** 修改地址(需校验归属) */
    void update(Long userId, Long id, UserAddressDTO dto);

    /** 删除地址(需校验归属) */
    void delete(Long userId, Long id);

    /** 设为默认地址 */
    void setDefault(Long userId, Long id);
}
