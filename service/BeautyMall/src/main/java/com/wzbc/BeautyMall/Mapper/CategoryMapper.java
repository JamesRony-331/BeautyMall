package com.wzbc.BeautyMall.Mapper;

import com.wzbc.BeautyMall.entity.PO.CategoryPO;
import com.wzbc.BeautyMall.entity.VO.Category.CategoryTreeVO;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface CategoryMapper {
    CategoryPO selectById(@Param("id") Long id);
    List<CategoryPO> selectList(@Param("parentId") Long parentId, @Param("status") Integer status);
    List<CategoryPO> selectAllForUpdate();
    int insert(CategoryPO category);
    int updateById(CategoryPO category);
    int deleteById(@Param("id") Long id);
    List<CategoryTreeVO> selectEnabledCategories(@Param("parentId") Long parentId);
}
