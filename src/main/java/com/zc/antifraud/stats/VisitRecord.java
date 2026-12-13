package com.zc.antifraud.stats;

import java.time.Instant;

/**
 * 最近一条页面访问记录（不保存原始 IP）
 *
 * @param visitorKey 访客指纹前缀
 * @param userId     已登录用户 ID（匿名时为 null）
 * @param username   已登录用户名（匿名时为 null）
 * @param nickname   已登录用户昵称（匿名时为 null）
 * @param pagePath   访问的页面
 * @param visitedAt  访问时间
 */
public record VisitRecord(String visitorKey, Long userId, String username, String nickname,
                          String pagePath, Instant visitedAt) {
}
