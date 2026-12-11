package com.wzbc.BeautyMall.entity.PO;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class CategoryPO {
    private Long id;
    private Long parentId;
    private String categoryName;
    private Integer sortOrder;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
