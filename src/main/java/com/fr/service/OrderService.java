package com.fr.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fr.javaBean.Order;
import com.fr.javaBean.OrderItem;

import java.util.List;
import java.util.Map;

public interface OrderService {
    int addOrder(Order order);
    int addOrderItem(OrderItem orderItem);
    List<Order> findOrderList(QueryWrapper<Order> queryWrapper);
    int updateOrder(Order order);
    int deleteOrder(String orderId);
    
    /**
     * 分页查询订单列表
     * @param page 分页对象
     * @param queryWrapper 查询条件
     * @return 分页结果
     */
    Page<Order> findOrdersByPage(Page<Order> page, QueryWrapper<Order> queryWrapper);
    
    /**
     * 根据订单ID查询订单详情（包含订单项和商品信息）
     * @param orderId 订单ID
     * @return 包含订单、订单项和商品信息的Map
     */
    Map<String, Object> findOrderDetail(String orderId);
    
    /**
     * 更新订单状态（仅更新status字段，避免外键约束问题）
     * @param orderId 订单ID
     * @param status 新状态值
     * @return 更新的行数
     */
    int updateOrderStatus(String orderId, int status);
    
    /**
     * 获取指定条件的订单数量
     * @param queryWrapper 查询条件
     * @return 订单数量
     */
    int count(QueryWrapper<Order> queryWrapper);
    
    /**
     * 获取总销售额
     * @return 总销售额
     */
    double getTotalSales();
    
    /**
     * 获取指定月份的销售额
     * @param year 年份
     * @param month 月份
     * @return 该月销售额
     */
    double getSalesByMonth(int year, int month);
}
