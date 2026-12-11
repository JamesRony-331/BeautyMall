package com.wzbc.BeautyMall.Service.impl;

import com.wzbc.BeautyMall.Exception.BusinessException;
import com.wzbc.BeautyMall.Mapper.CartMapper;
import com.wzbc.BeautyMall.Service.CartService;
import com.wzbc.BeautyMall.Service.ProductSkuService;
import com.wzbc.BeautyMall.entity.PO.CartPO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class CartServiceImpl implements CartService {
    @Autowired private CartMapper cartMapper;
    @Autowired private ProductSkuService productSkuService;

    @Override
    @Transactional
    public Long addItem(Long userId, Long skuId, Integer quantity) {
        validateQuantity(quantity);
        requirePositive(skuId, "SKU ID必须大于0");
        lockUser(userId);
        CartPO existing = cartMapper.selectByUserAndSku(userId, skuId);
        if (existing != null) {
            long total = (long) existing.getQuantity() + quantity;
            if (total > Integer.MAX_VALUE) throw new BusinessException("购买数量过大");
            // 复用更新service方法；此处已在addItem的事务内。
            updateQuantity(userId, existing.getId(), (int) total);
            return existing.getId();
        }
        validateSku(skuId, quantity);
        CartPO item = new CartPO();
        item.setUserId(userId);
        item.setSkuId(skuId);
        item.setQuantity(quantity);
        item.setCreatedAt(LocalDateTime.now());
        item.setUpdatedAt(item.getCreatedAt());
        cartMapper.insert(item);
        return item.getId();
    }

    @Override
    @Transactional
    public void updateQuantity(Long userId, Long id, Integer quantity) {
        validateQuantity(quantity);
        requirePositive(id, "购物车明细ID必须大于0");
        lockUser(userId);
        CartPO item = cartMapper.selectByUserAndId(userId, id);
        if (item == null) throw new BusinessException("购物车商品不存在");
        validateSku(item.getSkuId(), quantity);
        item.setQuantity(quantity);
        item.setUpdatedAt(LocalDateTime.now());
        if (cartMapper.updateQuantity(item) == 0) throw new BusinessException("购物车商品不存在");
    }

    @Override
    public List<CartPO> listItems(Long userId) {
        requirePositive(userId, "用户ID必须大于0");
        return cartMapper.selectByUser(userId);
    }

    @Override
    @Transactional
    public void deleteItem(Long userId, Long id) {
        requirePositive(id, "购物车明细ID必须大于0");
        lockUser(userId);
        if (cartMapper.deleteByUserAndId(userId, id) == 0) throw new BusinessException("购物车商品不存在");
    }

    private void lockUser(Long userId) {
        requirePositive(userId, "用户ID必须大于0");
        if (cartMapper.lockUser(userId) == null) throw new BusinessException("用户不存在");
    }

    private void validateSku(Long skuId, int quantity) {
        var sku = productSkuService.getSku(skuId);
        if (!Integer.valueOf(1).equals(sku.getStatus())) throw new BusinessException("商品SKU已停用");
        if (sku.getStock() == null || quantity > sku.getStock()) throw new BusinessException("商品库存不足");
    }

    private void validateQuantity(Integer quantity) {
        if (quantity == null || quantity <= 0) throw new BusinessException("购买数量必须大于0");
    }

    private void requirePositive(Long value, String message) {
        if (value == null || value <= 0) throw new BusinessException(message);
    }
}
