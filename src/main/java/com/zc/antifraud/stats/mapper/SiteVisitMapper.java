package com.zc.antifraud.stats.mapper;

import com.zc.antifraud.stats.entity.SiteVisit;
import org.apache.ibatis.annotations.Mapper;

/**
 * 页面访问记录表数据访问
 */
@Mapper
public interface SiteVisitMapper {

    int insert(SiteVisit visit);
}
