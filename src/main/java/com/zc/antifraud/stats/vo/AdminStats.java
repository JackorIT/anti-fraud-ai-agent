package com.zc.antifraud.stats.vo;

import java.util.List;

/**
 * 管理后台统计数据
 *
 * @param totalVisits      累计页面访问次数
 * @param todayVisits      今日页面访问次数
 * @param last7DaysVisits  近 7 天页面访问次数
 * @param last30DaysVisits 近 30 天页面访问次数
 * @param uniqueVisitors   独立访客数（按访客指纹去重）
 * @param registeredUsers  注册用户数
 * @param activeUsers30d   近 30 天有对话的用户数
 * @param totalConversations 累计会话数
 * @param totalMessages    累计消息数
 * @param todayMessages    今日消息数
 * @param last7DaysMessages 近 7 天消息数
 * @param visitPageSizes    最近访问记录可选每页条数
 * @param defaultVisitPageSize 最近访问记录默认每页条数
 */
public record AdminStats(
        long totalVisits,
        long todayVisits,
        long last7DaysVisits,
        long last30DaysVisits,
        long uniqueVisitors,
        long registeredUsers,
        long activeUsers30d,
        long totalConversations,
        long totalMessages,
        long todayMessages,
        long last7DaysMessages,
        List<PageStat> topPages,
        List<DailyStat> dailyTrend,
        List<UserUsage> userUsages,
        List<Integer> visitPageSizes,
        int defaultVisitPageSize) {
}
