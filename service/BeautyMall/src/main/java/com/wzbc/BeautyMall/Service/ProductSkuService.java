package com.wzbc.BeautyMall.Service;

import com.wzbc.BeautyMall.entity.DTO.ProductDTO.ProductSkuSaveDTO;
import com.wzbc.BeautyMall.entity.PO.ProductSkuPO;
import java.util.List;

public interface ProductSkuService {
    Long createSku(ProductSkuSaveDTO dto);
    void updateSku(Long id, ProductSkuSaveDTO dto);
    void deleteSku(Long id);
    ProductSkuPO getSku(Long id);
    /** productId 不传查询全部，传入时只查询该商品 SKU。 */
    List<ProductSkuPO> listSkus(Long productId);
}
