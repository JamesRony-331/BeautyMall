package com.wzbc.BeautyMall.Controller;

import com.wzbc.BeautyMall.Service.CategoryService;
import com.wzbc.BeautyMall.entity.DTO.CategoryDTO.CategorySaveDTO;
import com.wzbc.BeautyMall.entity.VO.ResponseVO;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/category")
public class CategoryController extends ABaseController {
    @Autowired
    private CategoryService categoryService;

    @PostMapping
    public ResponseVO create(@Valid @RequestBody CategorySaveDTO dto) {
        return getSuccessResponseVO(categoryService.createCategory(dto));
    }

    @PutMapping("/{id}")
    public ResponseVO update(@PathVariable Long id, @Valid @RequestBody CategorySaveDTO dto) {
        categoryService.updateCategory(id, dto);
        return getSuccessResponseVO("分类修改成功");
    }

    @DeleteMapping("/{id}")
    public ResponseVO delete(@PathVariable Long id) {
        categoryService.deleteCategory(id);
        return getSuccessResponseVO("分类删除成功");
    }

    @GetMapping("/{id}")
    public ResponseVO detail(@PathVariable Long id) {
        return getSuccessResponseVO(categoryService.getCategory(id));
    }

    @GetMapping("/list")
    public ResponseVO list(@RequestParam(required = false) Long parentId,
                           @RequestParam(required = false) Integer status) {
        return getSuccessResponseVO(categoryService.listCategories(parentId, status));
    }

    @GetMapping("/tree-list")
    public ResponseVO treeList() {
        return getSuccessResponseVO(categoryService.getCategoryTree());
    }


}
