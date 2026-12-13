package com.zc.antifraud.stats;

import java.time.Instant;

/**
 * 单个用户的使用情况
 *
 * @param userId        用户 ID
 * @param username      用户名
 * @param nickname      昵称
 * @param visits        该用户产生的页面浏览次数
 * @param conversations 该用户的会话数
 * @param messages      该用户的消息数
 * @param lastVisitAt   最近一次浏览时间
 * @param lastMessageAt 最近一次发送消息时间
 */
public record UserUsage(Long userId, String username, String nickname, long visits, long conversations,
                        long messages, Instant lastVisitAt, Instant lastMessageAt) {
}
