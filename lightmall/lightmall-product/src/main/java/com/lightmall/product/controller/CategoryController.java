package com.lightmall.product.controller;

import com.lightmall.common.result.Result;
import com.lightmall.product.model.vo.CategoryTreeVO;
import com.lightmall.product.service.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 分类 Controller
 *
 * <p>对应接口文档 3.1:GET /category/tree → 分类树(三级)</p>
 */
@RestController
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    /** 3.1 获取三级分类树 */
    @GetMapping("/category/tree")
    public Result<List<CategoryTreeVO>> categoryTree() {
        return Result.success(categoryService.getCategoryTree());
    }
}
