package com.fr.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fr.javaBean.Order;
import com.fr.javaBean.OrderItem;
import com.fr.mapper.OrderItemMapper;
import com.fr.mapper.OrderMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class OrderServiceImpl implements OrderService {

    @Resource
    OrderMapper orderMapper;

    @Resource
    OrderItemMapper orderItemMapper;

    @Override
    @Transactional
    public int addOrder(Order order) {
        return orderMapper.insert(order);
    }

    @Override
    @Transactional
    public int addOrderItem(OrderItem orderItem) {
        return orderItemMapper.insert(orderItem);
    }

    @Override
    public List<Order> findOrderList(QueryWrapper<Order> queryWrapper) {
        return orderMapper.selectList(queryWrapper);
    }

    @Override
    @Transactional
    public int updateOrder(Order order) {
        return orderMapper.updateById(order);
    }

    @Override
    @Transactional
    public int deleteOrder(String orderId) {
        return orderMapper.deleteById(orderId);
    }

    /**
     * 分页查询订单列表
     */
    @Override
    public Page<Order> findOrdersByPage(Page<Order> page, QueryWrapper<Order> queryWrapper) {
        return orderMapper.selectPage(page, queryWrapper);
    }

    /**
     * 根据订单ID查询订单详情（包含订单项和商品信息）
     */
    @Override
    public Map<String, Object> findOrderDetail(String orderId) {
        Map<String, Object> result = new HashMap<>();
        
        // 查询订单基本信息
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            return null;
        }
        result.put("order", order);
        
        // 查询订单项及商品信息
        List<Map<String, Object>> orderItems = orderItemMapper.getOrderItemsWithGoods(orderId);
        result.put("orderItems", orderItems);
        
        return result;
    }
    
    /**
     * 更新订单状态（仅更新status字段，避免外键约束问题）
     */
    @Override
    @Transactional
    public int updateOrderStatus(String orderId, int status) {
        UpdateWrapper<Order> updateWrapper = new UpdateWrapper<>();
        updateWrapper.eq("id", orderId).set("status", status);
        return orderMapper.update(null, updateWrapper);
    }
    
    @Override
    public int count(QueryWrapper<Order> queryWrapper) {
        return orderMapper.selectCount(queryWrapper).intValue();
    }
    
    @Override
    public double getTotalSales() {
        return orderMapper.getTotalSales();
    }
    
    @Override
    public double getSalesByMonth(int year, int month) {
        return orderMapper.getSalesByMonth(year, month);
    }
}
