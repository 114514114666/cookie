package com.fr.javaBean;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 商品分类实体类
 * 注意：type 是 MySQL 保留关键字，必须使用反引号包裹
 */
@Data
@TableName("`type`")
public class Type {

    /**
     * 分类ID（主键，自增）
     * 注意：必须使用 Integer 而非 int，否则 MyBatis-Plus 的 selectById 可能无法正常工作
     */
    @TableId(value = "id", type = IdType.AUTO)
    Integer id;

    /**
     * 分类名称
     */
    String name;
}
