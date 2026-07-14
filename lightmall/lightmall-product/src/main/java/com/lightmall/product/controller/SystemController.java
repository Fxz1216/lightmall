package com.lightmall.product.controller;

import com.lightmall.common.result.Result;
import com.lightmall.product.model.vo.BannerVO;
import com.lightmall.product.model.vo.NoticeVO;
import com.lightmall.product.service.SystemService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 系统 Controller(Banner / 公告)
 */
@RestController
@RequestMapping("/system")
@RequiredArgsConstructor
public class SystemController {

    private final SystemService systemService;

    /**
     * 获取 Banner 列表(按 sort_order 排序)
     */
    @GetMapping("/banners")
    public Result<List<BannerVO>> banners() {
        return Result.success(systemService.getBanners());
    }

    /**
     * 获取公告列表
     */
    @GetMapping("/notices")
    public Result<List<NoticeVO>> notices() {
        return Result.success(systemService.getNotices());
    }
}
