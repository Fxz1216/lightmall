package com.lightmall.seckill.controller;

import com.lightmall.common.context.UserContext;
import com.lightmall.common.result.Result;
import com.lightmall.seckill.model.dto.SeckillExecuteDTO;
import com.lightmall.seckill.model.vo.SeckillPathVO;
import com.lightmall.seckill.model.vo.SeckillProductVO;
import com.lightmall.seckill.model.vo.SeckillResultVO;
import com.lightmall.seckill.model.vo.SeckillSessionVO;
import com.lightmall.seckill.service.SeckillExecuteService;
import com.lightmall.seckill.service.SeckillPathService;
import com.lightmall.seckill.service.SeckillProductService;
import com.lightmall.seckill.service.SeckillSessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 秒杀控制器 - 对应接口文档 8.1-8.4 */
@RestController
@RequestMapping("/seckill")
@RequiredArgsConstructor
public class SeckillController {

    private final SeckillSessionService sessionService;
    private final SeckillProductService productService;
    private final SeckillPathService pathService;
    private final SeckillExecuteService executeService;

    /** 8.1 秒杀场次列表 */
    @GetMapping("/sessions")
    public Result<List<SeckillSessionVO>> sessions() {
        return Result.success(sessionService.listSessions());
    }

    /** 8.2 秒杀商品列表 */
    @GetMapping("/products/{sessionId}")
    public Result<List<SeckillProductVO>> products(@PathVariable Long sessionId) {
        return Result.success(productService.listBySession(sessionId));
    }

    /** 8.3 获取秒杀链接(MD5 动态 key) */
    @GetMapping("/path/{seckillId}")
    public Result<SeckillPathVO> generatePath(@PathVariable Long seckillId) {
        Long userId = UserContext.getUserId();
        return Result.success(pathService.generatePath(seckillId, userId));
    }

    /** 8.4 执行秒杀 */
    @PostMapping("/execute")
    public Result<SeckillResultVO> execute(@RequestBody @jakarta.validation.Valid SeckillExecuteDTO dto) {
        Long userId = UserContext.getUserId();
        // 从前端传来的 pathKey 可能以 /seckill/execute?key=xxx 形式
        String pathKey = dto.getPathKey();
        if (pathKey != null && pathKey.contains("=")) {
            pathKey = pathKey.substring(pathKey.lastIndexOf("=") + 1);
        }
        dto.setPathKey(pathKey);
        return Result.success(executeService.execute(dto, userId));
    }

    /** 查询秒杀结果(前端轮询) */
    @GetMapping("/result/{orderNo}")
    public Result<SeckillResultVO> result(@PathVariable String orderNo) {
        Long userId = UserContext.getUserId();
        return Result.success(executeService.getResult(orderNo, userId));
    }
}
