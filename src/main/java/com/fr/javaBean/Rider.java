package com.fr.javaBean;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 骑手实体类，对应数据库 rider 表
 * MyBatis-Plus 自动将驼峰字段名映射为下划线字段名
 */
@Data
@TableName("rider")
public class Rider {
    /** 主键ID */
    private Integer id;
    
    /** 骑手登录账号 */
    private String username;
    
    /** 登录密码 */
    private String password;
    
    /** 骑手真实姓名 */
    private String name;
    
    /** 手机号 */
    private String phone;
    
    /** 身份证号 */
    private String idCard;
    
    /** 车牌号/车辆标识 */
    private String plateNo;
    
    /** 状态: 1=在职, 0=禁用 */
    private Integer status;
    
    /** 在线状态: 1=在线, 0=离线 */
    private Integer online;
    
    /** 累计配送单量 */
    private Integer totalDeliveries;
    
    /** 累计配送收入 */
    private BigDecimal totalIncome;
    
    /** 评分 0.0~5.0 */
    private BigDecimal rating;
    
    /** 创建时间 */
    private String createTime;
    
    /** 最后登录时间 */
    private String loginTime;
}