package com.fr.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fr.javaBean.OrderItem;
import com.fr.mapper.OrderItemMapper;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

@Service
public class OrderItemServiceImpl implements OrderItemService {

    @Resource
    OrderItemMapper orderItemMapper;

    @Override
    public List<OrderItem> findOrderItemList(QueryWrapper<OrderItem> queryWrapper) {
        return orderItemMapper.selectList(queryWrapper);
    }

    @Override
    @org.springframework.transaction.annotation.Transactional
    public int deleteByOrderId(String orderId) {
        QueryWrapper<OrderItem> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("order_id", orderId);
        return orderItemMapper.delete(queryWrapper);
    }

    @Override
    public List<Map<String, Object>> getTopSellingGoodsWithInfo() {
        return orderItemMapper.getTopSellingGoodsWithInfo();
    }
}
