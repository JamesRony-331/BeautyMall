package com.wzbc.BeautyMall.Service;

import com.wzbc.BeautyMall.entity.DTO.ProductDTO.ProductSaveDTO;
import com.wzbc.BeautyMall.entity.PO.ProductPO;
import java.util.List;
import com.wzbc.BeautyMall.entity.VO.PageVO;

public interface ProductService {
    PageVO<ProductPO> pageProducts(int pageNum, int pageSize, Long categoryId, Integer status);

    Long createProduct(ProductSaveDTO dto);
    void updateProduct(Long id, ProductSaveDTO dto);
    void deleteProduct(Long id);
    ProductPO getProduct(Long id);
    /** categoryId 为空查询全部；传入时包含分类本身及其启用的后代分类。 */
    List<ProductPO> listProducts(Long categoryId, Integer status);
}
