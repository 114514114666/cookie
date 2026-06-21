package com.fr.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.fr.javaBean.Delivery;
import com.fr.mapper.DeliveryMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 配送单服务实现类
 * 实现配送单相关的业务逻辑
 */
@Service
public class DeliveryServiceImpl implements DeliveryService {

    @Resource
    private DeliveryMapper deliveryMapper;

    @Override
    @Transactional
    public int addDelivery(Delivery delivery) {
        return deliveryMapper.insert(delivery);
    }

    @Override
    @Transactional
    public int updateDelivery(Delivery delivery) {
        return deliveryMapper.updateById(delivery);
    }

    @Override
    public Delivery findById(Integer id) {
        return deliveryMapper.selectById(id);
    }

    @Override
    public List<Delivery> findByRiderId(Integer riderId) {
        QueryWrapper<Delivery> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("rider_id", riderId)
                    .orderByDesc("create_time");
        return deliveryMapper.selectList(queryWrapper);
    }

    @Override
    public Delivery findByOrderId(String orderId) {
        QueryWrapper<Delivery> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("order_id", orderId);
        return deliveryMapper.selectOne(queryWrapper);
    }

    @Override
    public List<Delivery> findByStatus(Integer riderId, Integer status) {
        QueryWrapper<Delivery> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("rider_id", riderId)
                    .eq("status", status)
                    .orderByDesc("create_time");
        return deliveryMapper.selectList(queryWrapper);
    }

    @Override
    @Transactional
    public int updateStatus(Integer id, int status) {
        UpdateWrapper<Delivery> updateWrapper = new UpdateWrapper<>();
        updateWrapper.eq("id", id).set("status", status);
        return deliveryMapper.update(null, updateWrapper);
    }

    @Override
    public int countByRiderAndStatus(Integer riderId, Integer status) {
        QueryWrapper<Delivery> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("rider_id", riderId)
                    .eq("status", status);
        return deliveryMapper.selectCount(queryWrapper).intValue();
    }

    @Override
    public int countTodayDeliveries(Integer riderId) {
        // 统计当天的完成配送数（status=2 且 delivery_time 是今天）
        QueryWrapper<Delivery> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("rider_id", riderId)
                    .eq("status", 2)
                    .apply("DATE_FORMAT(delivery_time, '%Y-%m-%d') = DATE_FORMAT(NOW(), '%Y-%m-%d')");
        return deliveryMapper.selectCount(queryWrapper).intValue();
    }

    @Override
    public BigDecimal getTodayIncome(Integer riderId) {
        // 查询今天的配送总收入
        QueryWrapper<Delivery> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("rider_id", riderId)
                    .eq("status", 2)
                    .apply("DATE_FORMAT(delivery_time, '%Y-%m-%d') = DATE_FORMAT(NOW(), '%Y-%m-%d')");
        List<Delivery> deliveries = deliveryMapper.selectList(queryWrapper);
        
        BigDecimal totalIncome = BigDecimal.ZERO;
        for (Delivery delivery : deliveries) {
            if (delivery.getRiderIncome() != null) {
                totalIncome = totalIncome.add(delivery.getRiderIncome());
            }
        }
        return totalIncome;
    }

    @Override
    public BigDecimal getMonthIncome(Integer riderId) {
        // 查询本月的配送总收入（本月已完成配送）
        QueryWrapper<Delivery> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("rider_id", riderId)
                    .eq("status", 2)
                    .apply("DATE_FORMAT(delivery_time, '%Y-%m') = DATE_FORMAT(NOW(), '%Y-%m')");
        List<Delivery> deliveries = deliveryMapper.selectList(queryWrapper);

        BigDecimal totalIncome = BigDecimal.ZERO;
        for (Delivery delivery : deliveries) {
            if (delivery.getRiderIncome() != null) {
                totalIncome = totalIncome.add(delivery.getRiderIncome());
            }
        }
        return totalIncome;
    }

    @Override
    public List<Delivery> findTodayDeliveries(Integer riderId) {
        // 查询今天已完成配送的明细列表
        QueryWrapper<Delivery> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("rider_id", riderId)
                    .eq("status", 2)
                    .apply("DATE_FORMAT(delivery_time, '%Y-%m-%d') = DATE_FORMAT(NOW(), '%Y-%m-%d')")
                    .orderByDesc("delivery_time");
        return deliveryMapper.selectList(queryWrapper);
    }

    @Override
    public List<Map<String, Object>> findAvailableOrders() {
        // 多表联查：管理员已发货(status=3)且尚未完成配送的可接取订单
        return deliveryMapper.findAvailableOrders();
    }
}