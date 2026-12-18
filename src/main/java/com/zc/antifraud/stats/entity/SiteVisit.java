package com.zc.antifraud.stats.entity;

import lombok.Data;

import java.time.Instant;

/**
 * 页面访问记录表 site_visit
 */
@Data
public class SiteVisit {

    private Long id;

    private String visitorKey;

    private Long userId;

    private String pagePath;

    private Instant createdAt;
}
