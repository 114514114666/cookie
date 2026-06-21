package com.fr.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fr.javaBean.Log;

import java.util.List;

/**
 * 操作日志 Service 接口
 */
public interface LogService {
    
    /**
     * 记录一条操作日志
     * @param username 用户名
     * @param action 操作类型
     * @param target 操作目标
     * @param description 描述
     * @param ip IP地址
     * @return 新增的日志条数
     */
    int addLog(String username, String action, String target, String description, String ip);
    
    /**
     * 分页查询日志
     */
    Page<Log> findLogsByPage(Page<Log> page, QueryWrapper<Log> queryWrapper);
    
    /**
     * 查询所有日志
     */
    List<Log> findAllLogs();
    
    /**
     * 根据条件查询日志列表
     */
    List<Log> findLogs(QueryWrapper<Log> queryWrapper);
    
    /**
     * 删除指定日期之前的日志
     * @param beforeDate 截止日期（删除此日期之前的日志）
     * @return 删除的日志条数
     */
    int deleteLogsBeforeDate(java.util.Date beforeDate);
    
    /**
     * 统计日志总数
     */
    int count(QueryWrapper<Log> queryWrapper);
    
    /**
     * 统计指定日期之前的日志数量（用于清理日志前的统计）
     */
    int countLogsBeforeDateForClean(java.util.Date beforeDate);
}
