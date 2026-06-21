package com.fr.javaBean;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

/**
 * 操作日志实体类
 * 记录管理员的所有操作，包括新增、修改、删除、登录等
 */
@Data
@TableName("`log`")
public class Log {

    @TableId(value = "id", type = IdType.AUTO)
    Integer id;         // 日志ID
    
    String username;     // 操作用户名
    String action;       // 操作类型（如：LOGIN, DELETE_GOODS, EDIT_USER 等）
    String target;       // 操作目标（如：商品ID=5、用户ID=10 等）
    String description;  // 详细描述
    String ip;           // 操作IP地址
    Date createTime;     // 创建时间
    
    @TableField(exist = false)
    String createTimeStr; // 格式化后的时间字符串（非数据库字段）
    
    /**
     * 根据操作类型返回对应的CSS类名（用于日志列表显示不同颜色的标签）
     */
    public String getActionClass() {
        if (action == null) return "action-default";
        String lower = action.toLowerCase();
        if (lower.contains("login")) return "action-login";
        if (lower.contains("delete")) return "action-delete";
        if (lower.contains("edit") || lower.contains("update")) return "action-edit";
        if (lower.contains("password") || lower.contains("change")) return "action-password";
        if (lower.contains("clean")) return "action-clean";
        if (lower.contains("register")) return "action-register";
        if (lower.contains("pay") || lower.contains("order")) return "action-order";
        if (lower.contains("cart") || lower.contains("add_to")) return "action-cart";
        if (lower.contains("view")) return "action-view";
        if (lower.contains("cancel")) return "action-cancel";
        return "action-default";
    }
}
