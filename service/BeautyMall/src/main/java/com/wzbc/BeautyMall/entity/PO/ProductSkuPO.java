package com.wzbc.BeautyMall.entity.PO;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class ProductSkuPO {
    private Long id;
    private Long productId;
    private String skuCode;
    private String skuName;
    private String barcode;
    private JsonNode specValues;
    private String imageUrl;
    private BigDecimal price;
    private Integer stock;
    private Integer status;
    private Integer sortOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
