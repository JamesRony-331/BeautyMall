package com.wzbc.BeautyMall.Service;

import com.wzbc.BeautyMall.entity.PO.CartPO;
import java.util.List;

public interface CartService {
    /** 同一用户同一SKU重复加入时，累加数量。 */
    Long addItem(Long userId, Long skuId, Integer quantity);
    /** 将数量设置为指定值，不是累加。 */
    void updateQuantity(Long userId, Long id, Integer quantity);
    List<CartPO> listItems(Long userId);
    void deleteItem(Long userId, Long id);
}
