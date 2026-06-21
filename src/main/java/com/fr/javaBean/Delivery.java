package com.fr.javaBean;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 配送单实体类，对应 delivery 表
 * 记录每个订单的配送流程信息
 */
@Data
@TableName("delivery")
public class Delivery {
    /** 主键ID */
    private Integer id;
    
    /** 关联订单ID */
    private String orderId;
    
    /** 骑手ID */
    private Integer riderId;
    
    /** 配送状态: 0=待接单, 1=配送中, 2=已送达 */
    private Integer status;
    
    /** 分配时间（管理员分配订单给骑手的时间） */
    private String assignTime;
    
    /** 取餐时间（骑手确认取餐的时间） */
    private String pickupTime;
    
    /** 送达时间（骑手确认送达的时间） */
    private String deliveryTime;
    
    /** 备注信息 */
    private String remark;
    
    /** 本次配送收入 */
    private BigDecimal riderIncome;
    
    /** 创建时间 */
    private String createTime;
}