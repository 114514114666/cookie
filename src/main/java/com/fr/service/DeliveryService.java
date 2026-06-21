package com.fr.service;

import com.fr.javaBean.Delivery;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 配送单服务接口
 * 定义配送单相关的业务逻辑方法
 */
public interface DeliveryService {

    /**
     * 新增配送单
     * @param delivery 配送单对象
     * @return 影响的行数
     */
    int addDelivery(Delivery delivery);

    /**
     * 更新配送单信息
     * @param delivery 配送单对象
     * @return 影响的行数
     */
    int updateDelivery(Delivery delivery);

    /**
     * 根据ID查询配送单
     * @param id 配送单ID
     * @return 配送单对象
     */
    Delivery findById(Integer id);

    /**
     * 根据骑手ID查询配送单列表
     * @param riderId 骑手ID
     * @return 配送单列表
     */
    List<Delivery> findByRiderId(Integer riderId);

    /**
     * 根据订单ID查询配送单
     * @param orderId 订单ID
     * @return 配送单对象
     */
    Delivery findByOrderId(String orderId);

    /**
     * 按骑手和配送状态查询配送单列表
     * @param riderId 骑手ID
     * @param status 配送状态: 0=待接单, 1=配送中, 2=已送达
     * @return 配送单列表
     */
    List<Delivery> findByStatus(Integer riderId, Integer status);

    /**
     * 更新配送单状态
     * @param id 配送单ID
     * @param status 新状态值
     * @return 影响的行数
     */
    int updateStatus(Integer id, int status);

    /**
     * 统计骑手指定状态的配送单数量
     * @param riderId 骑手ID
     * @param status 配送状态
     * @return 配送单数量
     */
    int countByRiderAndStatus(Integer riderId, Integer status);

    /**
     * 统计骑手今日完成的配送单数量
     * @param riderId 骑手ID
     * @return 今日完成数量
     */
    int countTodayDeliveries(Integer riderId);

    /**
     * 获取骑手今日收入
     * @param riderId 骑手ID
     * @return 今日收入
     */
    BigDecimal getTodayIncome(Integer riderId);

    /**
     * 获取骑手本月收入
     * @param riderId 骑手ID
     * @return 本月收入
     */
    BigDecimal getMonthIncome(Integer riderId);

    /**
     * 获取骑手今日完成的配送单列表（用于收入明细）
     * @param riderId 骑手ID
     * @return 今日完成的配送单列表
     */
    List<Delivery> findTodayDeliveries(Integer riderId);

    /**
     * 多表联查可接取订单
     * 查询管理员已发货且尚未完成的订单（order.status=3 且无配送记录或配送状态=0）
     * @return 可接取订单列表（Map包含orderId, total, userName, phone, address, goodsSummary, riderIncome等字段）
     */
    List<Map<String, Object>> findAvailableOrders();
}