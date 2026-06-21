package com.fr.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fr.javaBean.Delivery;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 配送单数据访问层，继承 MyBatis-Plus 的 BaseMapper
 * 提供配送单表的基础 CRUD 操作
 */
public interface DeliveryMapper extends BaseMapper<Delivery> {

    /**
     * 多表联查可接取订单
     * 查询管理员已发货(status=3)且尚未完成配送的订单，
     * 关联 order、orderitem、goods 表获取完整信息
     * @return 可接取订单列表（包含订单信息、用户信息、商品摘要、配送收入）
     */
    @Select("SELECT " +
            "  o.id AS orderId, " +
            "  o.total, " +
            "  o.name AS userName, " +
            "  o.phone, " +
            "  o.address, " +
            "  o.datetime, " +
            "  d.id AS deliveryId, " +
            "  d.status AS deliveryStatus, " +
            "  d.rider_id AS riderId, " +
            "  d.rider_income AS riderIncome, " +
            "  d.assign_time AS assignTime, " +
            "  d.remark, " +
            "  GROUP_CONCAT(DISTINCT g.name SEPARATOR '、') AS goodsSummary " +
            "FROM `order` o " +
            "LEFT JOIN delivery d ON o.id = d.order_id AND d.status != 2 " +
            "LEFT JOIN orderitem oi ON o.id = oi.order_id " +
            "LEFT JOIN goods g ON oi.goods_id = g.id " +
            "WHERE o.status = 3 " +
            "  AND (d.id IS NULL OR d.status = 0) " +
            "GROUP BY o.id " +
            "ORDER BY o.datetime DESC")
    List<Map<String, Object>> findAvailableOrders();
}