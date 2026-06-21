package com.fr.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fr.javaBean.Cart;
import com.fr.javaBean.CartGoodsDTO;
import org.apache.ibatis.annotations.Result;
import org.apache.ibatis.annotations.Results;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface CartMapper extends BaseMapper<Cart> {

    @Select("SELECT c.id, c.good_id, c.user_name, g.intro, c.amount, c.price, c.total_price, g.cover, g.name, t.name as typeName " +
            "FROM cart c LEFT JOIN goods g ON c.good_id = g.id " +
            "LEFT JOIN type t ON g.type_id = t.id " +
            "WHERE c.user_name = #{userName} " +
            "ORDER BY c.id DESC")
    @Results({
        @Result(column = "id", property = "id"),
        @Result(column = "good_id", property = "goodId"),
        @Result(column = "user_name", property = "userName"),
        @Result(column = "intro", property = "intro"),
        @Result(column = "amount", property = "amount"),
        @Result(column = "price", property = "price"),
        @Result(column = "total_price", property = "totalPrice"),
        @Result(column = "cover", property = "cover"),
        @Result(column = "name", property = "name"),
        @Result(column = "typeName", property = "typeName")
    })
    List<CartGoodsDTO> findCartGoodsList(String userName);

    @Select("SELECT COUNT(*) FROM cart WHERE user_name = #{userName}")
    long countByUserName(String userName);

}
