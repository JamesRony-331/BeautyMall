package com.wzbc.BeautyMall.Controller;

import com.wzbc.BeautyMall.Service.ProductSkuService;
import com.wzbc.BeautyMall.entity.DTO.ProductDTO.ProductSkuSaveDTO;
import com.wzbc.BeautyMall.entity.VO.ResponseVO;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/product-sku")
public class ProductSkuController extends ABaseController {
    @Autowired
    private ProductSkuService productSkuService;
    @PostMapping
    public ResponseVO create(@Valid @RequestBody ProductSkuSaveDTO dto) {
        return getSuccessResponseVO(productSkuService.createSku(dto));
    }
    @PutMapping("/{id}")
    public ResponseVO update(@PathVariable Long id, @Valid @RequestBody ProductSkuSaveDTO dto) {
        productSkuService.updateSku(id, dto);
        return getSuccessResponseVO("SKU修改成功");
    }
    @DeleteMapping("/{id}")
    public ResponseVO delete(@PathVariable Long id) {
        productSkuService.deleteSku(id);
        return getSuccessResponseVO("SKU删除成功");
    }
    @GetMapping("/{id}")
    public ResponseVO detail(@PathVariable Long id) {
        return getSuccessResponseVO(productSkuService.getSku(id));
    }
    @GetMapping("/list")
    public ResponseVO list(@RequestParam(required = false) Long productId) {
        return getSuccessResponseVO(productSkuService.listSkus(productId));
    }
}
