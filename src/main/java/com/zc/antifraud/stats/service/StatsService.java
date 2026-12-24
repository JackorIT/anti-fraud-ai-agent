package com.zc.antifraud.stats.service;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import com.zc.antifraud.stats.entity.SiteVisit;
import com.zc.antifraud.stats.mapper.SiteVisitMapper;
import com.zc.antifraud.stats.mapper.StatsMapper;
import com.zc.antifraud.stats.vo.AdminStats;
import com.zc.antifraud.stats.vo.DailyStat;
import com.zc.antifraud.stats.vo.PageStat;
import com.zc.antifraud.stats.vo.RecentVisitPage;
import com.zc.antifraud.stats.vo.UserUsage;
import com.zc.antifraud.stats.vo.VisitRecord;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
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

    private final List<Integer> visitPageSizes;

    private final int defaultVisitPageSize;

    public StatsService(@Value("${app.stats.recent-visits-page-sizes:15,20,30,50,100}") String pageSizes,
                        @Value("${app.stats.recent-visits-default-page-size:15}") int defaultPageSize) {
        LinkedHashSet<Integer> parsed = new LinkedHashSet<>();
        for (String part : pageSizes.split(",")) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            int size;
            try {
                size = Integer.parseInt(trimmed);
            } catch (NumberFormatException e) {
                throw new IllegalStateException("app.stats.recent-visits-page-sizes 必须是逗号分隔的正整数", e);
            }
            if (size <= 0) {
                throw new IllegalStateException("app.stats.recent-visits-page-sizes 中的值必须大于 0");
            }
            parsed.add(size);
        }
        if (parsed.isEmpty()) {
            throw new IllegalStateException("app.stats.recent-visits-page-sizes 不能为空");
        }
        if (!parsed.contains(defaultPageSize)) {
            throw new IllegalStateException("app.stats.recent-visits-default-page-size 必须在可选分页条数列表中");
        }
        this.visitPageSizes = List.copyOf(parsed);
        this.defaultVisitPageSize = defaultPageSize;
    }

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
                visitPageSizes,
                defaultVisitPageSize);
    }

    /**
     * 分页查询最近访问记录，每页条数只允许配置中的可选值，其他值按配置的默认值处理。
     *
     * @param page     页码，从 1 开始
     * @param pageSize 每页条数
     * @return 分页结果，页码超过总页数时返回最后一页
     */
    public RecentVisitPage getRecentVisits(Integer page, Integer pageSize) {
        int safePage = page == null || page < 1 ? 1 : page;
        int safePageSize = pageSize != null && visitPageSizes.contains(pageSize)
                ? pageSize : defaultVisitPageSize;
        long total = statsMapper.countVisitsTotal();
        int totalPages = (int) Math.max(1, (total + safePageSize - 1) / safePageSize);
        int targetPage = Math.min(safePage, totalPages);
        int offset = (targetPage - 1) * safePageSize;
        List<VisitRecord> records = statsMapper.selectRecentVisits(offset, safePageSize);
        return new RecentVisitPage(records, total, targetPage, safePageSize);
    }

    private String normalizePath(String pagePath) {
        if (StrUtil.isBlank(pagePath)) {
            return "/";
        }
        return pagePath.length() > MAX_PATH_LENGTH ? pagePath.substring(0, MAX_PATH_LENGTH) : pagePath;
    }
}
