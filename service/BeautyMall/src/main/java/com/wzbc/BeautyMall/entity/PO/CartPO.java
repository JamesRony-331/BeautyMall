package com.wzbc.BeautyMall.entity.PO;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class CartPO {
    private Long id;
    private Long userId;
    private Long skuId;
    private Integer quantity;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
