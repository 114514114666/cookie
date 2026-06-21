package com.fr.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fr.javaBean.OrderItem;

import java.util.List;
import java.util.Map;

public interface OrderItemService {
    List<OrderItem> findOrderItemList(QueryWrapper<OrderItem> queryWrapper);
    int deleteByOrderId(String orderId);
    List<Map<String, Object>> getTopSellingGoodsWithInfo();
}
