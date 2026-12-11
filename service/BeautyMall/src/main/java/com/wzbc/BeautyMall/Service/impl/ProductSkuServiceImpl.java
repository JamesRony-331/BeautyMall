package com.wzbc.BeautyMall.Service.impl;

import com.wzbc.BeautyMall.Exception.BusinessException;
import com.wzbc.BeautyMall.Mapper.ProductSkuMapper;
import com.wzbc.BeautyMall.Service.ProductService;
import com.wzbc.BeautyMall.Service.ProductSkuService;
import com.wzbc.BeautyMall.entity.DTO.ProductDTO.ProductSkuSaveDTO;
import com.wzbc.BeautyMall.entity.PO.ProductSkuPO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ProductSkuServiceImpl implements ProductSkuService {
    @Autowired
    private ProductSkuMapper productSkuMapper;
    @Autowired
    private ProductService productService;

    @Override
    @Transactional
    public Long createSku(ProductSkuSaveDTO dto) {
        validate(dto);
        productService.getProduct(dto.getProductId());
        checkCode(dto.getSkuCode().trim(), null);
        ProductSkuPO sku = toPO(dto);
        sku.setCreatedAt(sku.getUpdatedAt());
        try { productSkuMapper.insert(sku); }
        catch (DuplicateKeyException e) { throw new BusinessException("SKU编码已存在"); }
        return sku.getId();
    }
    @Override
    @Transactional
    public void updateSku(Long id, ProductSkuSaveDTO dto) {
        getSku(id);
        validate(dto);
        productService.getProduct(dto.getProductId());
        checkCode(dto.getSkuCode().trim(), id);
        ProductSkuPO sku = toPO(dto);
        sku.setId(id);
        try { productSkuMapper.updateById(sku); }
        catch (DuplicateKeyException e) { throw new BusinessException("SKU编码已存在"); }
    }
    @Override
    @Transactional
    public void deleteSku(Long id) {
        getSku(id);
        try {
            if (productSkuMapper.deleteById(id) == 0) throw new BusinessException("SKU不存在");
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException("SKU已被其他数据引用，不能删除");
        }
    }
    @Override
    public ProductSkuPO getSku(Long id) {
        if (id == null || id <= 0) throw new BusinessException("SKU ID必须大于0");
        ProductSkuPO sku = productSkuMapper.selectById(id);
        if (sku == null) throw new BusinessException("SKU不存在");
        return sku;
    }
    @Override
    public List<ProductSkuPO> listSkus(Long productId) {
        if (productId != null) productService.getProduct(productId);
        return productSkuMapper.selectList(productId);
    }
    private void checkCode(String code, Long id) {
        ProductSkuPO existing = productSkuMapper.selectByCode(code);
        if (existing != null && !existing.getId().equals(id)) throw new BusinessException("SKU编码已存在");
    }
    private void validate(ProductSkuSaveDTO dto) {
        if (dto == null || dto.getProductId() == null || dto.getProductId() <= 0
                || dto.getSkuCode() == null || dto.getSkuCode().isBlank() || dto.getSkuCode().length() > 64
                || dto.getSkuName() == null || dto.getSkuName().isBlank() || dto.getSkuName().length() > 200
                || (dto.getBarcode() != null && dto.getBarcode().length() > 64)
                || dto.getSpecValues() == null || !dto.getSpecValues().isObject()
                || (dto.getImageUrl() != null && dto.getImageUrl().length() > 500)
                || dto.getPrice() == null || dto.getPrice().signum() < 0
                || dto.getPrice().compareTo(new BigDecimal("99999999.99")) > 0
                || dto.getPrice().scale() > 2 || dto.getStock() == null || dto.getStock() < 0
                || dto.getStatus() == null || (dto.getStatus() != 0 && dto.getStatus() != 1)
                || dto.getSortOrder() == null) {
            throw new BusinessException("SKU参数无效：规格必须是JSON对象，价格最多两位小数且库存非负，状态为0或1");
        }
    }
    private ProductSkuPO toPO(ProductSkuSaveDTO dto) {
        ProductSkuPO sku = new ProductSkuPO();
        sku.setProductId(dto.getProductId());
        sku.setSkuCode(dto.getSkuCode().trim());
        sku.setSkuName(dto.getSkuName().trim());
        sku.setBarcode(dto.getBarcode());
        sku.setSpecValues(dto.getSpecValues());
        sku.setImageUrl(dto.getImageUrl() == null || dto.getImageUrl().isBlank() ? null : dto.getImageUrl().trim());
        sku.setPrice(dto.getPrice());
        sku.setStock(dto.getStock());
        sku.setStatus(dto.getStatus());
        sku.setSortOrder(dto.getSortOrder());
        sku.setUpdatedAt(LocalDateTime.now());
        return sku;
    }
}
