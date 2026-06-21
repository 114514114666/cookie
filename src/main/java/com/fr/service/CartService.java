package com.fr.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fr.javaBean.Cart;
import com.fr.javaBean.CartGoodsDTO;

import java.util.List;

public interface CartService {
    long findCartCount(QueryWrapper<Cart> cartQueryWrapper);
    int addToCart(Cart cart);
    List<Cart> findCartList(QueryWrapper<Cart> cartQueryWrapper);
    int updateCart(Cart cart);
    int deleteFromCart(int id);
    List<CartGoodsDTO> findCartGoodsList(String userName);
    long countByUserName(String userName);
    int deleteByUserName(String userName);
}
