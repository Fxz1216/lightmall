package com.lightmall.product.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lightmall.common.redis.RedisConstants;
import com.lightmall.common.redis.RedisService;
import com.lightmall.common.util.JsonUtils;
import com.lightmall.product.mapper.BannerMapper;
import com.lightmall.product.mapper.NoticeMapper;
import com.lightmall.product.model.entity.Banner;
import com.lightmall.product.model.entity.Notice;
import com.lightmall.product.model.vo.BannerVO;
import com.lightmall.product.model.vo.NoticeVO;
import com.lightmall.product.service.SystemService;
import com.fasterxml.jackson.core.type.TypeReference;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 系统服务实现(Banner / 公告)
 *
 * <p>均使用 Redis 缓存(30min TTL)。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SystemServiceImpl implements SystemService {

    private final BannerMapper bannerMapper;
    private final NoticeMapper noticeMapper;
    private final RedisService redisService;

    /** Banner 缓存 key */
    private static final String BANNER_KEY = RedisConstants.PREFIX + "system:banners";
    /** 公告缓存 key */
    private static final String NOTICE_KEY = RedisConstants.PREFIX + "system:notices";
    /** 缓存 TTL:30 分钟 */
    private static final long TTL = 30 * 60;

    @Override
    public List<BannerVO> getBanners() {
        // 1. 查询 Redis
        String json = redisService.get(BANNER_KEY);
        if (json != null) {
            log.debug("[Banner] Redis 缓存命中");
            return JsonUtils.fromJson(json, new TypeReference<List<BannerVO>>() {});
        }

        // 2. 查询 DB:启用中,按 sort_order 升序
        List<Banner> banners = bannerMapper.selectList(
                new LambdaQueryWrapper<Banner>()
                        .eq(Banner::getStatus, 1)
                        .orderByAsc(Banner::getSortOrder));
        List<BannerVO> vos = banners.stream().map(this::toBannerVO).collect(Collectors.toList());

        // 3. 写入 Redis
        redisService.set(BANNER_KEY, JsonUtils.toJson(vos), TTL, TimeUnit.SECONDS);
        log.debug("[Banner] 回源 DB 并写入缓存, 数量={}", vos.size());
        return vos;
    }

    @Override
    public List<NoticeVO> getNotices() {
        // 1. 查询 Redis
        String json = redisService.get(NOTICE_KEY);
        if (json != null) {
            log.debug("[公告] Redis 缓存命中");
            return JsonUtils.fromJson(json, new TypeReference<List<NoticeVO>>() {});
        }

        // 2. 查询 DB:启用中,按创建时间倒序
        List<Notice> notices = noticeMapper.selectList(
                new LambdaQueryWrapper<Notice>()
                        .eq(Notice::getStatus, 1)
                        .orderByDesc(Notice::getCreateTime));
        List<NoticeVO> vos = notices.stream().map(this::toNoticeVO).collect(Collectors.toList());

        // 3. 写入 Redis
        redisService.set(NOTICE_KEY, JsonUtils.toJson(vos), TTL, TimeUnit.SECONDS);
        log.debug("[公告] 回源 DB 并写入缓存, 数量={}", vos.size());
        return vos;
    }

    private BannerVO toBannerVO(Banner b) {
        BannerVO vo = new BannerVO();
        vo.setId(b.getId());
        vo.setTitle(b.getTitle());
        vo.setImageUrl(b.getImageUrl());
        vo.setLinkUrl(b.getLinkUrl());
        vo.setSortOrder(b.getSortOrder());
        return vo;
    }

    private NoticeVO toNoticeVO(Notice n) {
        NoticeVO vo = new NoticeVO();
        vo.setId(n.getId());
        vo.setTitle(n.getTitle());
        vo.setContent(n.getContent());
        vo.setType(n.getType());
        return vo;
    }
}
