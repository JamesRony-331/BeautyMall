package com.wzbc.BeautyMall.Service.impl;

import com.wzbc.BeautyMall.Exception.BusinessException;
import com.wzbc.BeautyMall.Mapper.ProductMapper;
import com.wzbc.BeautyMall.Service.CategoryService;
import com.wzbc.BeautyMall.Service.ProductService;
import com.wzbc.BeautyMall.entity.DTO.ProductDTO.ProductSaveDTO;
import com.wzbc.BeautyMall.entity.PO.CategoryPO;
import com.wzbc.BeautyMall.entity.PO.ProductPO;
import com.wzbc.BeautyMall.entity.VO.Category.CategoryTreeVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import com.wzbc.BeautyMall.entity.VO.PageVO;

@Service
public class ProductServiceImpl implements ProductService {
    public static final String DEFAULT_COVER_IMAGE = "/images/product-default.svg";

    @Autowired
    private ProductMapper productMapper;
    @Autowired
    private CategoryService categoryService;

    @Override
    @Transactional
    public Long createProduct(ProductSaveDTO dto) {
        validate(dto);
        requireEnabledCategory(dto.getCategoryId());
        ProductPO product = toPO(dto);
        product.setCoverImage(DEFAULT_COVER_IMAGE);
        product.setCreatedAt(product.getUpdatedAt());
        productMapper.insert(product);
        return product.getId();
    }

    @Override
    @Transactional
    public void updateProduct(Long id, ProductSaveDTO dto) {
        getProduct(id);
        validate(dto);
        requireEnabledCategory(dto.getCategoryId());
        ProductPO product = toPO(dto);
        product.setId(id);
        // 更新 SQL 不修改封面与创建时间，为后续上传功能保留图片。
        productMapper.updateById(product);
    }

    @Override
    @Transactional
    public void deleteProduct(Long id) {
        getProduct(id);
        try {
            if (productMapper.deleteById(id) == 0) throw new BusinessException("商品不存在");
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException("商品已被其他数据引用，不能删除");
        }
    }

    @Override
    public ProductPO getProduct(Long id) {
        if (id == null || id <= 0) throw new BusinessException("商品ID必须大于0");
        ProductPO product = productMapper.selectById(id);
        if (product == null) throw new BusinessException("商品不存在");
        return product;
    }

    @Override
    public List<ProductPO> listProducts(Long categoryId, Integer status) {
        if (status != null && (status < 0 || status > 2)) throw new BusinessException("商品状态必须为0、1或2");
        return productMapper.selectList(resolveCategoryIds(categoryId), status);
    }

    @Override
    @Transactional(readOnly = true)
    public PageVO<ProductPO> pageProducts(int pageNum, int pageSize, Long categoryId, Integer status) {
        if (pageNum < 1 || pageSize < 1 || pageSize > 100) {
            throw new BusinessException("页码必须大于0，每页条数必须在1到100之间");
        }
        if (status != null && (status < 0 || status > 2)) {
            throw new BusinessException("商品状态必须为0、1或2");
        }
        List<Long> ids = resolveCategoryIds(categoryId);
        int count = productMapper.countProducts(ids, status);
        long offset = (long) (pageNum - 1) * pageSize;
        PageVO<ProductPO> page = new PageVO<>();
        page.setPageNum(pageNum);
        page.setPageSize(pageSize);
        page.setTotalCount(count);
        page.setTotal((int) ((count + (long) pageSize - 1) / pageSize));
        page.setRecords(offset >= count ? List.of() : productMapper.selectPage(ids, status, offset, pageSize));
        return page;
    }

    private List<Long> resolveCategoryIds(Long categoryId) {
        if (categoryId == null) return null;
        requireEnabledCategory(categoryId);
        CategoryTreeVO node = findNode(categoryService.getCategoryTree(), categoryId);
        // 祖先禁用时分类不在启用分类树中，空集合表示不匹配任何商品。
        if (node == null) return List.of();
        List<Long> ids = new ArrayList<>();
        collectIds(node, ids);
        return ids;
    }

    private CategoryTreeVO findNode(List<CategoryTreeVO> nodes, Long id) {
        if (nodes == null) return null;
        for (CategoryTreeVO node : nodes) {
            if (id.equals(node.getId())) return node;
            CategoryTreeVO found = findNode(node.getChildren(), id);
            if (found != null) return found;
        }
        return null;
    }

    private void collectIds(CategoryTreeVO node, List<Long> ids) {
        ids.add(node.getId());
        if (node.getChildren() != null) {
            for (CategoryTreeVO child : node.getChildren()) collectIds(child, ids);
        }
    }

    private void requireEnabledCategory(Long id) {
        CategoryPO category = categoryService.getCategory(id);
        if (!Integer.valueOf(1).equals(category.getStatus())) throw new BusinessException("商品分类已禁用");
    }

    private void validate(ProductSaveDTO dto) {
        if (dto == null || dto.getCategoryId() == null || dto.getCategoryId() <= 0
                || dto.getProductName() == null || dto.getProductName().isBlank() || dto.getProductName().length() > 200
                || (dto.getSubtitle() != null && dto.getSubtitle().length() > 255)
                || (dto.getBrandName() != null && dto.getBrandName().length() > 100)
                || dto.getStatus() == null || dto.getStatus() < 0 || dto.getStatus() > 2 || dto.getSortOrder() == null) {
            throw new BusinessException("商品参数无效，请检查分类、名称、状态及字段长度");
        }
    }

    private ProductPO toPO(ProductSaveDTO dto) {
        ProductPO product = new ProductPO();
        product.setCategoryId(dto.getCategoryId());
        product.setProductName(dto.getProductName().trim());
        product.setSubtitle(dto.getSubtitle());
        product.setBrandName(dto.getBrandName());
        product.setStatus(dto.getStatus());
        product.setSortOrder(dto.getSortOrder());
        product.setUpdatedAt(LocalDateTime.now());
        return product;
    }
}
