package com.wzbc.BeautyMall.Controller;

import com.wzbc.BeautyMall.Exception.BusinessException;
import com.wzbc.BeautyMall.Service.ProductService;
import com.wzbc.BeautyMall.Service.ProductSkuService;
import com.wzbc.BeautyMall.entity.PO.ProductPO;
import com.wzbc.BeautyMall.entity.VO.ResponseVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.util.Set;
import java.util.stream.Collectors;

/** 面向访客的商品读取接口，仅返回上架商品和启用的 SKU。 */
@RestController
@RequestMapping("/catalog")
public class CatalogController extends ABaseController {
    @Autowired private ProductService productService;
    @Autowired private ProductSkuService productSkuService;

    @GetMapping("/list")
    public ResponseVO list(@RequestParam(required = false) Long categoryId) {
        return getSuccessResponseVO(productService.listProducts(categoryId, 1));
    }

    @GetMapping("/skus")
    public ResponseVO allSkus() {
        Set<Long> visibleProductIds = productService.listProducts(null, 1).stream()
                .map(ProductPO::getId).collect(Collectors.toSet());
        return getSuccessResponseVO(productSkuService.listSkus(null).stream()
                .filter(sku -> visibleProductIds.contains(sku.getProductId()))
                .filter(sku -> Integer.valueOf(1).equals(sku.getStatus())).toList());
    }

    @GetMapping("/{id}")
    public ResponseVO detail(@PathVariable Long id) {
        ProductPO product = productService.getProduct(id);
        if (!Integer.valueOf(1).equals(product.getStatus())) throw new BusinessException("商品不存在或已下架");
        return getSuccessResponseVO(product);
    }

    @GetMapping("/{id}/skus")
    public ResponseVO skus(@PathVariable Long id) {
        ProductPO product = productService.getProduct(id);
        if (!Integer.valueOf(1).equals(product.getStatus())) throw new BusinessException("商品不存在或已下架");
        return getSuccessResponseVO(productSkuService.listSkus(id).stream()
                .filter(sku -> Integer.valueOf(1).equals(sku.getStatus())).toList());
    }
}
