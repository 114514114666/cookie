package com.fr.javaBean;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("`order`")
public class Order {

    private String id;
    private float total;
    private int amount;
    private int status;
    private int paytype;
    private String name;
    private String phone;
    private String address;
    private String datetime;

    @TableField("user_id")
    private int userId;

    /** 佣金金额（管理员可设置） */
    private Float commission;

    /** 配送时间（预计送达时间） */
    @TableField("delivery_time")
    private String deliveryTime;

    /** 配送状态: 0=未配送, 1=配送中, 2=已送达 */
    @TableField("delivery_status")
    private Integer deliveryStatus;

    /** 骑手名称 */
    @TableField("rider_name")
    private String riderName;

    /** 用户评分（1-5星） */
    private Integer rating;

    /** 用户评价内容 */
    private String review;

    /** 评价时间 */
    @TableField("review_time")
    private String reviewTime;

}
