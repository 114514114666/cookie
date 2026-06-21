package com.fr.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fr.javaBean.Log;
import com.fr.mapper.LogMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.Date;
import java.util.List;

/**
 * 操作日志 Service 实现类
 */
@Service
public class LogServiceImpl implements LogService {

    @Autowired
    private LogMapper logMapper;

    /**
     * 应用启动时自动检查并创建 log 表
     */
    @PostConstruct
    public void init() {
        try {
            // 尝试查询，如果表不存在会抛出异常
            logMapper.testTableExists();
            System.out.println("[日志] log 表已存在");
        } catch (Exception e) {
            // 表不存在，创建表
            System.out.println("[日志] log 表不存在，开始创建...");
            try {
                logMapper.createLogTable();
                System.out.println("[日志] log 表创建成功");
            } catch (Exception e2) {
                System.out.println("[日志] 建表失败，可能已存在: " + e2.getMessage());
            }
        }
    }

    @Override
    public int addLog(String username, String action, String target, String description, String ip) {
        Log log = new Log();
        log.setUsername(username);
        log.setAction(action);
        log.setTarget(target);
        log.setDescription(description);
        log.setIp(ip);
        log.setCreateTime(new Date());
        return logMapper.insert(log);
    }

    @Override
    public Page<Log> findLogsByPage(Page<Log> page, QueryWrapper<Log> queryWrapper) {
        if (queryWrapper == null) {
            queryWrapper = new QueryWrapper<>();
        }
        // 默认按时间倒序排列
        queryWrapper.orderByDesc("create_time");
        return logMapper.selectPage(page, queryWrapper);
    }

    @Override
    public List<Log> findAllLogs() {
        // 使用自定义SQL方法，避免type关键字问题
        return logMapper.findAllLogs();
    }

    @Override
    public List<Log> findLogs(QueryWrapper<Log> queryWrapper) {
        if (queryWrapper == null) {
            queryWrapper = new QueryWrapper<>();
        }
        queryWrapper.orderByDesc("create_time");
        return logMapper.selectList(queryWrapper);
    }

    @Override
    public int deleteLogsBeforeDate(Date beforeDate) {
        return logMapper.deleteLogsBeforeDate(beforeDate);
    }

    @Override
    public int count(QueryWrapper<Log> queryWrapper) {
        return logMapper.selectCount(queryWrapper).intValue();
    }

    @Override
    public int countLogsBeforeDateForClean(Date beforeDate) {
        return logMapper.countLogsBeforeDate(beforeDate);
    }
}
