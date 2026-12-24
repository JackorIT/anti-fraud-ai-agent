package com.zc.antifraud.stats.mapper;

import com.zc.antifraud.stats.vo.DailyStat;
import com.zc.antifraud.stats.vo.PageStat;
import com.zc.antifraud.stats.vo.UserUsage;
import com.zc.antifraud.stats.vo.VisitRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 访问统计查询
 */
@Mapper
public interface StatsMapper {

    /**
     * 统计累计页面访问次数
     *
     * @return 访问次数
     */
    long countVisitsTotal();

    /**
     * 统计今日页面访问次数
     *
     * @return 访问次数
     */
    long countVisitsToday();

    /**
     * 统计最近 N 天的页面访问次数（包含今天）
     *
     * @param days 天数
     * @return 访问次数
     */
    long countVisitsLastDays(@Param("days") int days);

    /**
     * 统计独立访客数，按访客指纹去重
     *
     * @return 独立访客数
     */
    long countDistinctVisitors();

    /**
     * 统计注册用户总数
     *
     * @return 用户数
     */
    long countUsers();

    /**
     * 统计最近 N 天有对话的活跃用户数
     *
     * @param days 天数
     * @return 活跃用户数
     */
    long countActiveUsersLastDays(@Param("days") int days);

    /**
     * 统计累计会话数
     *
     * @return 会话数
     */
    long countConversations();

    /**
     * 统计累计消息数（用户消息与 AI 回复）
     *
     * @return 消息数
     */
    long countMessages();

    /**
     * 统计今日消息数
     *
     * @return 消息数
     */
    long countMessagesToday();

    /**
     * 统计最近 N 天的消息数（包含今天）
     *
     * @param days 天数
     * @return 消息数
     */
    long countMessagesLastDays(@Param("days") int days);

    /**
     * 查询访问次数最多的前 10 个页面
     *
     * @return 页面访问量排名
     */
    List<PageStat> selectTopPages();

    /**
     * 查询近 14 天每天的页面访问数和消息数，用于后台趋势图
     *
     * @return 每日趋势列表
     */
    List<DailyStat> selectDailyTrend();

    /**
     * 查询每个用户的会话、消息和访问情况，最多返回 50 条
     *
     * @return 用户使用情况列表
     */
    List<UserUsage> selectUserUsages();

    /**
     * 分页查询页面访问记录，按访问时间倒序，登录用户显示身份，匿名访客只显示指纹前缀
     *
     * @param offset 偏移量
     * @param limit  每页条数
     * @return 当前页访问记录列表
     */
    List<VisitRecord> selectRecentVisits(@Param("offset") int offset, @Param("limit") int limit);
}
