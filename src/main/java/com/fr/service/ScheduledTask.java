package com.fr.service;

import com.fr.javaBean.Log;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Calendar;
import java.util.Date;

/**
 * 定时任务处理类
 * 主要功能：每天凌晨3点自动清理历史日志，保留当日数据
 */
@Component
public class ScheduledTask {

    @Autowired
    private LogService logService;

    /**
     * 定时删除历史日志
     * cron 表达式：秒 分 时 日 月 周
     * "0 0 3 * * ?" 表示每天凌晨3:00:00执行
     * 
     * 执行逻辑：
     * 1. 查询当日00:00:00之前的日志数量
     * 2. 删除这些历史日志
     * 3. 记录一条 CLEAN 类型的日志，表示本次清理操作
     * 4. 控制台输出清理数量
     */
    @Scheduled(cron = "0 0 3 * * ?")
    public void deleteOldLogs() {
        System.out.println("[定时任务] ========== 开始执行日志清理任务 ==========");
        
        try {
            // 获取当日00:00:00的时间
            Calendar calendar = Calendar.getInstance();
            calendar.set(Calendar.HOUR_OF_DAY, 0);
            calendar.set(Calendar.MINUTE, 0);
            calendar.set(Calendar.SECOND, 0);
            calendar.set(Calendar.MILLISECOND, 0);
            Date todayStart = calendar.getTime();
            
            // 查询需要删除的日志数量（只统计不是CLEAN类型的日志，避免重复计数）
            int oldLogCount = logService.countLogsBeforeDateForClean(todayStart);
            System.out.println("[定时任务] 今日00:00:00之前的日志数量: " + oldLogCount + " 条");
            
            // 执行删除操作
            int deletedCount = logService.deleteLogsBeforeDate(todayStart);
            System.out.println("[定时任务] 成功删除历史日志: " + deletedCount + " 条");
            
            // 记录清理操作日志
            logService.addLog("SYSTEM", "CLEAN", 
                    "清理 " + todayStart.toString() + " 之前的日志", 
                    "自动清理了 " + deletedCount + " 条历史日志", 
                    "127.0.0.1");
            
        } catch (Exception e) {
            System.out.println("[定时任务] 日志清理失败: " + e.getMessage());
            e.printStackTrace();
        }
        
        System.out.println("[定时任务] ========== 日志清理任务结束 ==========");
    }
}
