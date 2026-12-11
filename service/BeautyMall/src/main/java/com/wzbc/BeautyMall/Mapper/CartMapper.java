package com.wzbc.BeautyMall.Mapper;

import com.wzbc.BeautyMall.entity.PO.CartPO;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface CartMapper {
    Long lockUser(@Param("userId") Long userId);
    CartPO selectByUserAndSku(@Param("userId") Long userId, @Param("skuId") Long skuId);
    CartPO selectByUserAndId(@Param("userId") Long userId, @Param("id") Long id);
    List<CartPO> selectByUser(@Param("userId") Long userId);
    int insert(CartPO item);
    int updateQuantity(CartPO item);
    int deleteByUserAndId(@Param("userId") Long userId, @Param("id") Long id);
}
