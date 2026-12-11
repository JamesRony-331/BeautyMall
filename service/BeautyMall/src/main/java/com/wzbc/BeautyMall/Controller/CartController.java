package com.wzbc.BeautyMall.Controller;

import com.wzbc.BeautyMall.Service.CartService;
import com.wzbc.BeautyMall.Exception.BusinessException;
import com.wzbc.BeautyMall.entity.DTO.CartDTO.CartAddDTO;
import com.wzbc.BeautyMall.entity.DTO.CartDTO.CartQuantityDTO;
import com.wzbc.BeautyMall.entity.VO.ResponseVO;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/cart")
public class CartController extends ABaseController {
    @Autowired private CartService cartService;

    @PostMapping
    public ResponseVO add(@Valid @RequestBody CartAddDTO dto) {
        return getSuccessResponseVO(cartService.addItem(Long.valueOf(getUserId()), dto.getSkuId(), dto.getQuantity()));
    }

    @GetMapping
    public ResponseVO list(@RequestParam(required = false) Long userId) {
        Long currentUserId = Long.valueOf(getUserId());
        if (userId != null && !currentUserId.equals(userId)) {
            throw new BusinessException("只能查询本人的购物车");
        }
        return getSuccessResponseVO(cartService.listItems(currentUserId));
    }

    @PutMapping("/{id}")
    public ResponseVO update(@PathVariable Long id, @Valid @RequestBody CartQuantityDTO dto) {
        cartService.updateQuantity(Long.valueOf(getUserId()), id, dto.getQuantity());
        return getSuccessResponseVO("购物车数量修改成功");
    }

    @DeleteMapping("/{id}")
    public ResponseVO delete(@PathVariable Long id) {
        cartService.deleteItem(Long.valueOf(getUserId()), id);
        return getSuccessResponseVO("购物车商品删除成功");
    }
}
