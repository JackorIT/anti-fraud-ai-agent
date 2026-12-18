package com.zc.antifraud.chat.vo;

import java.time.Instant;

/**
 * 会话
 *
 * @param id          会话 ID（同时作为对话记忆的 conversationId）
 * @param agentType   所属应用：consultant（知识顾问）/ super_agent（超级智能体）
 * @param mode        对话模式：chat（智能对话）/ rag（知识库问答）
 * @param title       会话标题（取自该会话的第一条用户消息）
 */
public record Conversation(String id, String title, String agentType, String mode, Instant createdAt, Instant updatedAt) {
}
