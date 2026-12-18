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

    long countVisitsTotal();

    long countVisitsToday();

    long countVisitsLastDays(@Param("days") int days);

    long countDistinctVisitors();

    long countUsers();

    long countActiveUsersLastDays(@Param("days") int days);

    long countConversations();

    long countMessages();

    long countMessagesToday();

    long countMessagesLastDays(@Param("days") int days);

    List<PageStat> selectTopPages();

    List<DailyStat> selectDailyTrend();

    List<UserUsage> selectUserUsages();

    List<VisitRecord> selectRecentVisits();
}
