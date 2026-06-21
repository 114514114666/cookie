package com.fr.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fr.javaBean.Cart;
import com.fr.javaBean.CartGoodsDTO;
import com.fr.mapper.CartMapper;

import javax.annotation.Resource;
import java.util.List;

@org.springframework.stereotype.Service
public class CartServiceImpl implements CartService {

    @Resource
    CartMapper cartMapper;

    @Override
    public long findCartCount(QueryWrapper<Cart> cartQueryWrapper) {
        return cartMapper.selectCount(cartQueryWrapper);
    }

    @Override
    public int addToCart(Cart cart) {
        return cartMapper.insert(cart);
    }

    @Override
    public List<Cart> findCartList(QueryWrapper<Cart> cartQueryWrapper) {
        return cartMapper.selectList(cartQueryWrapper);
    }

    @Override
    public int updateCart(Cart cart) {
        return cartMapper.updateById(cart);
    }

    @Override
    public int deleteFromCart(int id) {
        return cartMapper.deleteById(id);
    }

    @Override
    public List<CartGoodsDTO> findCartGoodsList(String userName) {
        return cartMapper.findCartGoodsList(userName);
    }

    @Override
    public long countByUserName(String userName) {
        return cartMapper.countByUserName(userName);
    }

    @Override
    public int deleteByUserName(String userName) {
        QueryWrapper<Cart> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_name", userName);
        return cartMapper.delete(queryWrapper);
    }
}
