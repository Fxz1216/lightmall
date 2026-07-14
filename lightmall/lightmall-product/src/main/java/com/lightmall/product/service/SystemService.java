package com.lightmall.product.service;

import com.lightmall.product.model.vo.BannerVO;
import com.lightmall.product.model.vo.NoticeVO;

import java.util.List;

/**
 * 系统服务(Banner / 公告)
 */
public interface SystemService {

    /**
     * 获取启用中的 Banner 列表(按 sort_order 排序)
     *
     * <p>使用 Redis 缓存(30min TTL)。</p>
     */
    List<BannerVO> getBanners();

    /**
     * 获取启用中的公告列表
     *
     * <p>使用 Redis 缓存(30min TTL)。</p>
     */
    List<NoticeVO> getNotices();
}
