package com.wzbc.BeautyMall.Mapper;

import com.wzbc.BeautyMall.entity.PO.ProductSkuPO;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface ProductSkuMapper {
    int insert(ProductSkuPO sku);
    int updateById(ProductSkuPO sku);
    int deleteById(@Param("id") Long id);
    ProductSkuPO selectById(@Param("id") Long id);
    ProductSkuPO selectByCode(@Param("skuCode") String skuCode);
    List<ProductSkuPO> selectList(@Param("productId") Long productId);
}
