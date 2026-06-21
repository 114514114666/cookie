package com.fr.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fr.javaBean.Order;
import org.apache.ibatis.annotations.Select;

public interface OrderMapper extends BaseMapper<Order> {
    
    @Select("SELECT COALESCE(SUM(total), 0) FROM `order`")
    double getTotalSales();
    
    @Select("SELECT COALESCE(SUM(total), 0) FROM `order` WHERE DATE_FORMAT(datetime, '%Y-%m') = CONCAT(#{year}, '-', LPAD(#{month}, 2, '0'))")
    double getSalesByMonth(int year, int month);
}
