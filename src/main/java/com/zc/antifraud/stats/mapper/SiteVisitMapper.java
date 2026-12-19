package com.zc.antifraud.stats.mapper;

import com.zc.antifraud.stats.entity.SiteVisit;
import org.apache.ibatis.annotations.Mapper;

/**
 * 页面访问记录表数据访问
 */
@Mapper
public interface SiteVisitMapper {

    /**
     * 插入一次页面浏览记录，只保存访客指纹、用户 ID 与页面路径，不保存原始 IP
     *
     * @param visit 访问记录
     * @return 影响行数
     */
    int insert(SiteVisit visit);
}
