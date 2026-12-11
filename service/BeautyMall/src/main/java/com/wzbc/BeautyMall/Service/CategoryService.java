package com.wzbc.BeautyMall.Service;

import com.wzbc.BeautyMall.entity.DTO.CategoryDTO.CategorySaveDTO;
import com.wzbc.BeautyMall.entity.PO.CategoryPO;
import com.wzbc.BeautyMall.entity.VO.Category.CategoryTreeVO;

import java.util.List;

public interface CategoryService {
    Long createCategory(CategorySaveDTO dto);
    void updateCategory(Long id, CategorySaveDTO dto);
    void deleteCategory(Long id);
    CategoryPO getCategory(Long id);
    List<CategoryPO> listCategories(Long parentId, Integer status);

    List<CategoryTreeVO> getCategoryTree();
}
