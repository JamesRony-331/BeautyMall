package com.wzbc.BeautyMall.Controller;

import com.wzbc.BeautyMall.Service.ProductService;
import com.wzbc.BeautyMall.entity.DTO.ProductDTO.ProductSaveDTO;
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
@RequestMapping("/product")
public class ProductController extends ABaseController {
    @Autowired
    private ProductService productService;

    @PostMapping
    public ResponseVO create(@Valid @RequestBody ProductSaveDTO dto) {
        return getSuccessResponseVO(productService.createProduct(dto));
    }
    @PutMapping("/{id}")
    public ResponseVO update(@PathVariable Long id, @Valid @RequestBody ProductSaveDTO dto) {
        productService.updateProduct(id, dto);
        return getSuccessResponseVO("商品修改成功");
    }
    @DeleteMapping("/{id}")
    public ResponseVO delete(@PathVariable Long id) {
        productService.deleteProduct(id);
        return getSuccessResponseVO("商品删除成功");
    }
    @GetMapping("/{id}")
    public ResponseVO detail(@PathVariable Long id) {
        return getSuccessResponseVO(productService.getProduct(id));
    }
    @GetMapping("/list")
    public ResponseVO list(@RequestParam(required = false) Long categoryId,
                           @RequestParam(required = false) Integer status) {
        return getSuccessResponseVO(productService.listProducts(categoryId, status));
    }
    @GetMapping("/page")
    public ResponseVO page(@RequestParam(defaultValue = "1") int pageNum,
                           @RequestParam(defaultValue = "10") int pageSize,
                           @RequestParam(required = false) Long categoryId,
                           @RequestParam(required = false) Integer status) {
        return getSuccessResponseVO(productService.pageProducts(pageNum, pageSize, categoryId, status));
    }
}
