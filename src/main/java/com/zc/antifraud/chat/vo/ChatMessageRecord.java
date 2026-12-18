package com.zc.antifraud.chat.vo;

import java.time.Instant;

/**
 * 会话中的一条消息
 *
 * @param role    user（用户）/ assistant（AI）
 */
public record ChatMessageRecord(Long id, String role, String content, Instant createdAt) {
}
