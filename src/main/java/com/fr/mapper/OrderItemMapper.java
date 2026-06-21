package com.fr.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fr.javaBean.OrderItem;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

public interface OrderItemMapper extends BaseMapper<OrderItem> {
    
    /**
     * 查询销量排名前5的商品（关联goods表获取商品信息）
     * @return 包含商品信息和销量的Map列表
     */
    @Select("SELECT g.id, g.name, g.cover, g.price, g.intro, g.stock, g.type_id, SUM(oi.amount) as total_amount " +
            "FROM orderitem oi " +
            "LEFT JOIN goods g ON oi.goods_id = g.id " +
            "WHERE oi.goods_id IS NOT NULL AND g.id IS NOT NULL " +
            "GROUP BY g.id, g.name, g.cover, g.price, g.intro, g.stock, g.type_id " +
            "ORDER BY total_amount DESC " +
            "LIMIT 5")
    List<Map<String, Object>> getTopSellingGoodsWithInfo();
    
    /**
     * 根据订单ID查询订单项，关联查询商品名称和封面图片
     * @param orderId 订单ID
     * @return 包含订单项和商品信息的Map列表
     */
    @Select("SELECT oi.id, oi.price, oi.amount, oi.goods_id, oi.order_id, " +
            "g.name as goods_name, g.cover as goods_cover " +
            "FROM orderitem oi " +
            "LEFT JOIN goods g ON oi.goods_id = g.id " +
            "WHERE oi.order_id = #{orderId}")
    List<Map<String, Object>> getOrderItemsWithGoods(String orderId);
}
