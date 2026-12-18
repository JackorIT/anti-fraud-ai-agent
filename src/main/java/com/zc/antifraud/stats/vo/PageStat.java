package com.zc.antifraud.stats.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 页面访问量排名
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PageStat {

    private String path;

    private long visits;
}
