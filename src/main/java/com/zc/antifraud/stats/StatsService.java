package com.zc.antifraud.stats;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

/**
 * 站点访问统计：页面浏览上报与管理员统计数据查询
 */
@Service
public class StatsService {

    private static final int MAX_PATH_LENGTH = 128;

    private final JdbcTemplate jdbcTemplate;

    public StatsService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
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
        String visitorKey = DigestUtil.sha256Hex(
                StrUtil.blankToDefault(visitorIp, "unknown") + "|" + StrUtil.nullToEmpty(userAgent));
        jdbcTemplate.update(
                "INSERT INTO site_visit (visitor_key, user_id, page_path) VALUES (?, ?, ?)",
                visitorKey, userId, normalizePath(pagePath));
    }

    /**
     * 汇总管理后台需要的全部指标
     */
    public AdminStats getAdminStats() {
        String dailySql = """
                SELECT d.day::date AS day,
                       COALESCE(v.visits, 0) AS visits,
                       COALESCE(m.messages, 0) AS messages
                FROM generate_series(CURRENT_DATE - INTERVAL '13 days', CURRENT_DATE, INTERVAL '1 day') AS d(day)
                LEFT JOIN (
                    SELECT created_at::date AS day, COUNT(*) AS visits
                    FROM site_visit
                    WHERE created_at >= CURRENT_DATE - INTERVAL '13 days'
                    GROUP BY created_at::date
                ) v ON v.day = d.day::date
                LEFT JOIN (
                    SELECT created_at::date AS day, COUNT(*) AS messages
                    FROM chat_message
                    WHERE created_at >= CURRENT_DATE - INTERVAL '13 days'
                    GROUP BY created_at::date
                ) m ON m.day = d.day::date
                ORDER BY d.day
                """;

        List<DailyStat> dailyTrend = jdbcTemplate.query(dailySql,
                (rs, rowNum) -> new DailyStat(
                        rs.getDate("day").toLocalDate(),
                        rs.getLong("visits"),
                        rs.getLong("messages")));

        List<PageStat> topPages = jdbcTemplate.query(
                "SELECT page_path, COUNT(*) AS visits FROM site_visit "
                        + "GROUP BY page_path ORDER BY visits DESC, page_path LIMIT 10",
                (rs, rowNum) -> new PageStat(rs.getString("page_path"), rs.getLong("visits")));

        // 每个用户的使用情况；多表 LEFT JOIN 后用 DISTINCT 避免重复计数
        String userUsageSql = """
                SELECT u.id AS user_id, u.username, u.nickname,
                       COUNT(DISTINCT v.id) AS visits,
                       COUNT(DISTINCT c.id) AS conversations,
                       COUNT(DISTINCT m.id) AS messages,
                       MAX(v.created_at) AS last_visit_at,
                       MAX(m.created_at) AS last_message_at
                FROM app_user u
                LEFT JOIN site_visit v ON v.user_id = u.id
                LEFT JOIN chat_conversation c ON c.user_id = u.id
                LEFT JOIN chat_message m ON m.conversation_id = c.id
                GROUP BY u.id, u.username, u.nickname
                ORDER BY last_visit_at DESC NULLS LAST, u.id DESC
                LIMIT 50
                """;
        List<UserUsage> userUsages = jdbcTemplate.query(userUsageSql,
                (rs, rowNum) -> new UserUsage(
                        rs.getLong("user_id"),
                        rs.getString("username"),
                        rs.getString("nickname"),
                        rs.getLong("visits"),
                        rs.getLong("conversations"),
                        rs.getLong("messages"),
                        toInstant(rs.getTimestamp("last_visit_at")),
                        toInstant(rs.getTimestamp("last_message_at"))));

        List<VisitRecord> recentVisits = jdbcTemplate.query("""
                SELECT v.visitor_key, v.user_id, u.username, u.nickname, v.page_path, v.created_at AS visited_at
                FROM site_visit v
                LEFT JOIN app_user u ON u.id = v.user_id
                ORDER BY v.created_at DESC
                LIMIT 50
                """, (rs, rowNum) -> new VisitRecord(
                rs.getString("visitor_key").substring(0, 8),
                (Long) rs.getObject("user_id"),
                rs.getString("username"),
                rs.getString("nickname"),
                rs.getString("page_path"),
                toInstant(rs.getTimestamp("visited_at"))));

        return new AdminStats(
                count("SELECT COUNT(*) FROM site_visit"),
                count("SELECT COUNT(*) FROM site_visit WHERE created_at >= CURRENT_DATE"),
                count("SELECT COUNT(*) FROM site_visit WHERE created_at >= CURRENT_DATE - INTERVAL '7 days'"),
                count("SELECT COUNT(*) FROM site_visit WHERE created_at >= CURRENT_DATE - INTERVAL '30 days'"),
                count("SELECT COUNT(DISTINCT visitor_key) FROM site_visit"),
                count("SELECT COUNT(*) FROM app_user"),
                count("SELECT COUNT(DISTINCT user_id) FROM chat_conversation "
                        + "WHERE user_id IS NOT NULL AND updated_at >= CURRENT_DATE - INTERVAL '30 days'"),
                count("SELECT COUNT(*) FROM chat_conversation"),
                count("SELECT COUNT(*) FROM chat_message"),
                count("SELECT COUNT(*) FROM chat_message WHERE created_at >= CURRENT_DATE"),
                count("SELECT COUNT(*) FROM chat_message WHERE created_at >= CURRENT_DATE - INTERVAL '7 days'"),
                topPages,
                dailyTrend,
                userUsages,
                recentVisits);
    }

    private static Instant toInstant(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toInstant();
    }

    private long count(String sql, Object... args) {
        Long value = jdbcTemplate.queryForObject(sql, Long.class, args);
        return value == null ? 0L : value;
    }

    private String normalizePath(String pagePath) {
        if (StrUtil.isBlank(pagePath)) {
            return "/";
        }
        return pagePath.length() > MAX_PATH_LENGTH ? pagePath.substring(0, MAX_PATH_LENGTH) : pagePath;
    }
}
