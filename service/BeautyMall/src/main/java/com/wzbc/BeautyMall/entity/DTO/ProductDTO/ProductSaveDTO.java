package com.wzbc.BeautyMall.entity.DTO.ProductDTO;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 新增/完整编辑商品；封面由服务端处理。 */
@Data
public class ProductSaveDTO {
    @NotNull @Min(1)
    private Long categoryId;
    @NotBlank @Size(max = 200)
    private String productName;
    @Size(max = 255)
    private String subtitle;
    @Size(max = 100)
    private String brandName;
    @NotNull @Min(0) @Max(2)
    private Integer status = 0;
    @NotNull
    private Integer sortOrder = 0;
}
