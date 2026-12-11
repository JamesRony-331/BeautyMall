package com.wzbc.BeautyMall.entity.PO;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ProductPO {
    private Long id;
    private Long categoryId;
    private String productName;
    private String subtitle;
    private String brandName;
    private String coverImage;
    /** 0草稿，1上架，2下架。 */
    private Integer status;
    private Integer sortOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
