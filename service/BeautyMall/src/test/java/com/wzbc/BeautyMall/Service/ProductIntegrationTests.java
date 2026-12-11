package com.wzbc.BeautyMall.Service;

import com.wzbc.BeautyMall.Exception.BusinessException;
import com.wzbc.BeautyMall.Service.impl.CategoryServiceImpl;
import com.wzbc.BeautyMall.Service.impl.ProductServiceImpl;
import com.wzbc.BeautyMall.entity.DTO.ProductDTO.ProductSaveDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestExecutionListeners;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.support.DependencyInjectionTestExecutionListener;
import static org.junit.jupiter.api.Assertions.*;

@SpringJUnitConfig(ProductIntegrationTests.Config.class)
@TestExecutionListeners(listeners = DependencyInjectionTestExecutionListener.class,
        mergeMode = TestExecutionListeners.MergeMode.REPLACE_DEFAULTS)
class ProductIntegrationTests {
    @Configuration
    @Import({RoleServiceIntegrationTests.Config.class, CategoryServiceImpl.class, ProductServiceImpl.class})
    static class Config { }
    @Autowired private JdbcTemplate jdbc;
    @Autowired private ProductService productService;

    @BeforeEach void setup() {
        jdbc.execute("DROP ALL OBJECTS");
        jdbc.execute("CREATE TABLE product_category (id BIGINT PRIMARY KEY, parent_id BIGINT NOT NULL, category_name VARCHAR(100), sort_order INT, status INT, created_at TIMESTAMP, updated_at TIMESTAMP)");
        jdbc.execute("CREATE TABLE product (id BIGINT AUTO_INCREMENT PRIMARY KEY, category_id BIGINT NOT NULL REFERENCES product_category(id), product_name VARCHAR(200) NOT NULL, subtitle VARCHAR(255), brand_name VARCHAR(100), cover_image VARCHAR(500), status INT NOT NULL, sort_order INT NOT NULL, created_at TIMESTAMP NOT NULL, updated_at TIMESTAMP NOT NULL)");
        jdbc.update("INSERT INTO product_category (id,parent_id,category_name,sort_order,status) VALUES (1,0,'护肤',100,1),(2,1,'洁面',90,1),(3,2,'深层洁面',80,1),(4,0,'彩妆',70,1),(5,1,'停用分类',60,0)");
    }
    private ProductSaveDTO dto(long category, String name, int status) {
        ProductSaveDTO dto = new ProductSaveDTO();
        dto.setCategoryId(category); dto.setProductName(name); dto.setStatus(status);
        return dto;
    }
    @Test void createUpdateReadDeletePreservesCoverAndCreatedTime() {
        Long id = productService.createProduct(dto(2, "洁面乳", 0));
        var before = productService.getProduct(id);
        assertEquals(ProductServiceImpl.DEFAULT_COVER_IMAGE, before.getCoverImage());
        productService.updateProduct(id, dto(3, "新名称", 1));
        var after = productService.getProduct(id);
        assertEquals("新名称", after.getProductName());
        assertEquals(3L, after.getCategoryId());
        assertEquals(before.getCoverImage(), after.getCoverImage());
        assertEquals(before.getCreatedAt(), after.getCreatedAt());
        productService.deleteProduct(id);
        assertThrows(BusinessException.class, () -> productService.getProduct(id));
    }
    @Test void categoryQueryIncludesDescendantsAndFiltersStatus() {
        productService.createProduct(dto(1, "根分类商品", 1));
        productService.createProduct(dto(2, "子分类商品", 1));
        productService.createProduct(dto(3, "孙分类商品", 2));
        productService.createProduct(dto(4, "其他分类商品", 1));
        assertEquals(3, productService.listProducts(1L, null).size());
        assertEquals(2, productService.listProducts(1L, 1).size());
        assertEquals(2, productService.listProducts(2L, null).size());
        assertEquals(4, productService.listProducts(null, null).size());
    }
    @Test void invalidOrDisabledCategoryAndInvalidStatusRejected() {
        assertThrows(BusinessException.class, () -> productService.createProduct(dto(99, "商品", 1)));
        assertThrows(BusinessException.class, () -> productService.createProduct(dto(5, "商品", 1)));
        assertThrows(BusinessException.class, () -> productService.createProduct(dto(1, "商品", 3)));
        assertThrows(BusinessException.class, () -> productService.listProducts(null, 3));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM product", Integer.class));
    }
    @Test void sortOrderIsDescendingAndEmptyCategoryReturnsEmptyList() {
        Long first = productService.createProduct(dto(2, "默认排序", 1));
        ProductSaveDTO high = dto(2, "置顶", 1); high.setSortOrder(100);
        Long top = productService.createProduct(high);
        assertEquals(top, productService.listProducts(2L, null).getFirst().getId());
        assertEquals(first, productService.listProducts(2L, null).getLast().getId());
        assertTrue(productService.listProducts(4L, null).isEmpty());
    }
    @Test void paginatesFilteredDescendantsWithCorrectTotals() {
        Long first = productService.createProduct(dto(1, "根商品", 1));
        Long second = productService.createProduct(dto(2, "子商品", 1));
        Long third = productService.createProduct(dto(3, "孙商品", 1));
        productService.createProduct(dto(3, "下架商品", 2));
        productService.createProduct(dto(4, "其他分类", 1));
        var page = productService.pageProducts(1, 2, 1L, 1);
        assertEquals(3, page.getTotalCount());
        assertEquals(2, page.getTotal());
        assertEquals(third, page.getRecords().getFirst().getId());
        assertEquals(second, page.getRecords().getLast().getId());
        var last = productService.pageProducts(2, 2, 1L, 1);
        assertEquals(1, last.getRecords().size());
        assertEquals(first, last.getRecords().getFirst().getId());
        assertTrue(productService.pageProducts(3, 2, 1L, 1).getRecords().isEmpty());
        assertEquals(5, productService.pageProducts(1, 10, null, null).getTotalCount());
    }
    @Test void emptyAndInvalidPagination() {
        var empty = productService.pageProducts(1, 10, null, null);
        assertEquals(0, empty.getTotal());
        assertTrue(empty.getRecords().isEmpty());
        assertThrows(BusinessException.class, () -> productService.pageProducts(0, 10, null, null));
        assertThrows(BusinessException.class, () -> productService.pageProducts(1, 0, null, null));
        assertThrows(BusinessException.class, () -> productService.pageProducts(1, 101, null, null));
        assertThrows(BusinessException.class, () -> productService.pageProducts(1, 10, null, 3));
    }
}
