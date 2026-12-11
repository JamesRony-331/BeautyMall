package com.wzbc.BeautyMall.entity.DTO.ProductDTO;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.math.BigDecimal;

/** 新增或完整编辑 SKU。 */
@Data
public class ProductSkuSaveDTO {
    @NotNull @Min(1)
    private Long productId;
    @NotBlank @Size(max = 64)
    private String skuCode;
    @NotBlank @Size(max = 200)
    private String skuName;
    @Size(max = 64)
    private String barcode;
    @NotNull
    private JsonNode specValues;
    @Size(max = 500)
    private String imageUrl;
    @NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2)
    private BigDecimal price;
    @NotNull @Min(0)
    private Integer stock = 0;
    @NotNull @Min(0) @Max(1)
    private Integer status = 1;
    @NotNull
    private Integer sortOrder = 0;
}
