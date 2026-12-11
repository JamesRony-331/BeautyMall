package com.wzbc.BeautyMall.entity.DTO.CartDTO;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class CartQuantityDTO {
    @NotNull @Positive
    private Integer quantity;
}
