package com.wzbc.BeautyMall.Mapper;

import com.wzbc.BeautyMall.entity.PO.ProductPO;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface ProductMapper {
    int countProducts(@Param("categoryIds") List<Long> categoryIds, @Param("status") Integer status);
    List<ProductPO> selectPage(@Param("categoryIds") List<Long> categoryIds, @Param("status") Integer status,
                               @Param("offset") long offset, @Param("pageSize") int pageSize);

    int insert(ProductPO product);
    int updateById(ProductPO product);
    int deleteById(@Param("id") Long id);
    ProductPO selectById(@Param("id") Long id);
    List<ProductPO> selectList(@Param("categoryIds") List<Long> categoryIds,
                              @Param("status") Integer status);
}
