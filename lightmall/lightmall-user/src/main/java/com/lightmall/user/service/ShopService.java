package com.lightmall.user.service;

import com.lightmall.common.result.PageResult;
import com.lightmall.user.model.vo.ShopVO;

/**
 * 管理端商家服务
 */
public interface ShopService {

    /** 商家分页列表(关联 user 表取 ownerName) */
    PageResult<ShopVO> pageList(Integer page, Integer size);

    /** 修改商家状态(0-关闭 1-营业 2-违规冻结) */
    void updateStatus(Long id, Integer status);
}
