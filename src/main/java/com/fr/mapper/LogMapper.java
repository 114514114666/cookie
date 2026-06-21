package com.fr.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fr.javaBean.Log;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.Date;
import java.util.List;

/**
 * 操作日志 Mapper 接口
 * 注意：log 是 MySQL 保留关键字，必须使用反引号包裹表名
 */
@Mapper
public interface LogMapper extends BaseMapper<Log> {
    
    /**
     * 测试表是否存在（用于启动时检查
     */
    @Select("SELECT 1 FROM `log` LIMIT 1")
    int testTableExists();
    
    /**
     * 创建 log 表
     */
    @Update("CREATE TABLE IF NOT EXISTS `log` (" +
            "`id` INT NOT NULL AUTO_INCREMENT, " +
            "`username` VARCHAR(100), " +
            "`action` VARCHAR(100), " +
            "`target` VARCHAR(200), " +
            "`description` VARCHAR(500), " +
            "`ip` VARCHAR(50), " +
            "`create_time` DATETIME, " +
            "PRIMARY KEY (`id`)" +
            ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4")
    int createLogTable();
    
    /**
     * 删除指定日期之前的日志
     */
    @Delete("DELETE FROM `log` WHERE create_time < #{beforeDate}")
    int deleteLogsBeforeDate(@Param("beforeDate") Date beforeDate);
    
    /**
     * 查询指定日期之前的日志数量
     */
    @Select("SELECT COUNT(*) FROM `log` WHERE create_time < #{beforeDate}")
    int countLogsBeforeDate(@Param("beforeDate") Date beforeDate);
    
    /**
     * 查询所有日志（按时间倒序）
     */
    @Select("SELECT id, username, action, target, description, ip, create_time FROM `log` ORDER BY create_time DESC")
    List<Log> findAllLogs();
}
