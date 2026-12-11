package com.wzbc.BeautyMall.Service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wzbc.BeautyMall.Exception.BusinessException;
import com.wzbc.BeautyMall.Service.impl.ProductSkuServiceImpl;
import com.wzbc.BeautyMall.entity.DTO.ProductDTO.ProductSkuSaveDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestExecutionListeners;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.support.DependencyInjectionTestExecutionListener;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

@SpringJUnitConfig(ProductSkuIntegrationTests.Config.class)
@TestExecutionListeners(listeners = DependencyInjectionTestExecutionListener.class,
        mergeMode = TestExecutionListeners.MergeMode.REPLACE_DEFAULTS)
class ProductSkuIntegrationTests {
    @Configuration
    @Import({ProductIntegrationTests.Config.class, ProductSkuServiceImpl.class})
    static class Config { }
    @Autowired private JdbcTemplate jdbc;
    @Autowired private ProductSkuService service;

    @BeforeEach void setup() {
        jdbc.execute("DROP ALL OBJECTS");
        jdbc.execute("CREATE TABLE product (id BIGINT PRIMARY KEY, category_id BIGINT, product_name VARCHAR(200), subtitle VARCHAR(255), brand_name VARCHAR(100), cover_image VARCHAR(500), status INT, sort_order INT, created_at TIMESTAMP, updated_at TIMESTAMP)");
        // H2 与 MySQL JSON 参数写入语义不同，此处用 VARCHAR 验证 TypeHandler 的文本读写。
        jdbc.execute("CREATE TABLE product_sku (id BIGINT AUTO_INCREMENT PRIMARY KEY, product_id BIGINT NOT NULL REFERENCES product(id), sku_code VARCHAR(64) NOT NULL UNIQUE, sku_name VARCHAR(200) NOT NULL, barcode VARCHAR(64), spec_values VARCHAR(4000) NOT NULL, image_url VARCHAR(500), price DECIMAL(10,2) NOT NULL, stock INT NOT NULL, status INT NOT NULL, sort_order INT NOT NULL, created_at TIMESTAMP NOT NULL, updated_at TIMESTAMP NOT NULL)");
        jdbc.update("INSERT INTO product (id, product_name, cover_image) VALUES (1,'口红','/cover.svg'),(2,'洁面','/clean.svg')");
    }
    private ProductSkuSaveDTO dto(String code) {
        ProductSkuSaveDTO dto = new ProductSkuSaveDTO();
        dto.setProductId(1L); dto.setSkuCode(code); dto.setSkuName("正红色 3.5g");
        dto.setSpecValues(new ObjectMapper().createObjectNode().put("色号", "正红色").put("净含量", "3.5g"));
        dto.setPrice(new BigDecimal("99.90")); dto.setStock(20);
        return dto;
    }
    @Test void crudJsonPriceAndFallbackImage() {
        Long id = service.createSku(dto("RED"));
        var before = service.getSku(id);
        assertEquals("正红色", before.getSpecValues().get("色号").asText());
        assertEquals(new BigDecimal("99.90"), before.getPrice());
        assertEquals("/cover.svg", before.getImageUrl());
        assertNull(jdbc.queryForObject("SELECT image_url FROM product_sku WHERE id=?", String.class, id));
        var update = dto("RED"); update.setPrice(new BigDecimal("88.00")); update.setImageUrl("/sku.svg");
        service.updateSku(id, update);
        assertEquals("/sku.svg", service.getSku(id).getImageUrl());
        assertEquals(before.getCreatedAt(), service.getSku(id).getCreatedAt());
        service.deleteSku(id);
        assertThrows(BusinessException.class, () -> service.getSku(id));
    }
    @Test void filtersProductAndOrdersSku() {
        Long low = service.createSku(dto("LOW"));
        var top = dto("TOP"); top.setSortOrder(100);
        Long high = service.createSku(top);
        var other = dto("OTHER"); other.setProductId(2L); service.createSku(other);
        assertEquals(2, service.listSkus(1L).size());
        assertEquals(high, service.listSkus(1L).getFirst().getId());
        assertEquals(low, service.listSkus(1L).getLast().getId());
        assertEquals(3, service.listSkus(null).size());
    }
    @Test void rejectsDuplicateCodeAndMissingProduct() {
        service.createSku(dto("RED"));
        assertThrows(BusinessException.class, () -> service.createSku(dto("RED")));
        Long second = service.createSku(dto("SECOND"));
        assertThrows(BusinessException.class, () -> service.updateSku(second, dto("RED")));
        var missing = dto("MISSING"); missing.setProductId(999L);
        assertThrows(BusinessException.class, () -> service.createSku(missing));
        assertEquals(2, service.listSkus(null).size());
    }
    @Test void rejectsInvalidPriceStockAndJson() {
        var request = dto("INVALID"); request.setPrice(new BigDecimal("1.001"));
        assertThrows(BusinessException.class, () -> service.createSku(request));
        request.setPrice(new BigDecimal("-1.00"));
        assertThrows(BusinessException.class, () -> service.createSku(request));
        request.setPrice(new BigDecimal("1.00")); request.setStock(-1);
        assertThrows(BusinessException.class, () -> service.createSku(request));
        request.setStock(0); request.setSpecValues(new ObjectMapper().createArrayNode());
        assertThrows(BusinessException.class, () -> service.createSku(request));
        assertTrue(service.listSkus(null).isEmpty());
    }
}
