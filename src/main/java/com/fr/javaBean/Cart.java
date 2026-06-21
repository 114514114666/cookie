package com.fr.javaBean;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;


@Data
@TableName("cart")
public class Cart {

    int id;
    
    @TableField("good_id")
    String goodId;
    
    @TableField("user_name")
    String userName;
    
    String intro;
    int amount;
    float price;
    
    @TableField("total_price")
    float total_price;

}