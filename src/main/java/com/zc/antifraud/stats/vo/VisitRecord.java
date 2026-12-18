package com.zc.antifraud.stats.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * 最近一条页面访问记录（不保存原始 IP）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class VisitRecord {

    private String visitorKey;

    private Long userId;

    private String username;

    private String nickname;

    private String pagePath;

    private Instant visitedAt;
}
