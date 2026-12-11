package com.wzbc.BeautyMall.entity.DTO.CategoryDTO;

import jakarta.validation.constraints.*;
import lombok.Data;

/** 新增和完整编辑分类，parentId=0 表示一级分类。 */
@Data
public class CategorySaveDTO {
    @NotNull @Min(0)
    private Long parentId = 0L;
    @NotBlank @Size(max = 100)
    private String categoryName;
    @NotNull
    private Integer sortOrder = 0;
    @NotNull @Min(0) @Max(1)
    private Integer status = 1;
}
