package com.fr.javaBean;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("goods")
public class Goods {

    @TableId(value = "id", type = IdType.AUTO)
    Integer id;
    String name;
    String cover;
    String image1;
    String image2;
    String price;
    String intro;
    Integer stock;
    Integer type_id;
    
    @TableField("daytime")
    String daytime;
    
    @TableField(exist = false)
    String typeName;
    
    @TableField(exist = false)
    String description;

}
