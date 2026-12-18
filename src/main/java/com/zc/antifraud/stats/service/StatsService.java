package com.zc.antifraud.stats.service;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import com.zc.antifraud.stats.entity.SiteVisit;
import com.zc.antifraud.stats.mapper.SiteVisitMapper;
import com.zc.antifraud.stats.mapper.StatsMapper;
import com.zc.antifraud.stats.vo.AdminStats;
import com.zc.antifraud.stats.vo.DailyStat;
import com.zc.antifraud.stats.vo.PageStat;
import com.zc.antifraud.stats.vo.UserUsage;
import com.zc.antifraud.stats.vo.VisitRecord;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 站点访问统计：页面浏览上报与管理员统计数据查询
 */
@Service
public class StatsService {

    private static final int MAX_PATH_LENGTH = 128;

    @Resource
    private SiteVisitMapper siteVisitMapper;

    @Resource
    private StatsMapper statsMapper;

    /**
     * 记录一次页面浏览。只保存 IP + User-Agent 的哈希，不保存原始 IP。
     *
     * @param pagePath  页面路径
     * @param visitorIp 客户端 IP
     * @param userAgent 客户端 User-Agent
     * @param userId    已登录用户 ID（未登录时为 null）
     */
    public void recordVisit(String pagePath, String visitorIp, String userAgent, Long userId) {
        SiteVisit visit = new SiteVisit();
        visit.setVisitorKey(DigestUtil.sha256Hex(
                StrUtil.blankToDefault(visitorIp, "unknown") + "|" + StrUtil.nullToEmpty(userAgent)));
        visit.setUserId(userId);
        visit.setPagePath(normalizePath(pagePath));
        siteVisitMapper.insert(visit);
    }

    /**
     * 汇总管理后台需要的全部指标
     */
    public AdminStats getAdminStats() {
        List<DailyStat> dailyTrend = statsMapper.selectDailyTrend();
        List<PageStat> topPages = statsMapper.selectTopPages();
        List<UserUsage> userUsages = statsMapper.selectUserUsages();
        List<VisitRecord> recentVisits = statsMapper.selectRecentVisits();

        return new AdminStats(
                statsMapper.countVisitsTotal(),
                statsMapper.countVisitsToday(),
                statsMapper.countVisitsLastDays(7),
                statsMapper.countVisitsLastDays(30),
                statsMapper.countDistinctVisitors(),
                statsMapper.countUsers(),
                statsMapper.countActiveUsersLastDays(30),
                statsMapper.countConversations(),
                statsMapper.countMessages(),
                statsMapper.countMessagesToday(),
                statsMapper.countMessagesLastDays(7),
                topPages,
                dailyTrend,
                userUsages,
                recentVisits);
    }

    private String normalizePath(String pagePath) {
        if (StrUtil.isBlank(pagePath)) {
            return "/";
        }
        return pagePath.length() > MAX_PATH_LENGTH ? pagePath.substring(0, MAX_PATH_LENGTH) : pagePath;
    }
}
