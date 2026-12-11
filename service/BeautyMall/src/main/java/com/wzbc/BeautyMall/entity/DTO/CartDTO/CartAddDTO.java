package com.wzbc.BeautyMall.entity.DTO.CartDTO;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class CartAddDTO {
    @NotNull @Positive
    private Long skuId;
    @NotNull @Positive
    private Integer quantity;
}
