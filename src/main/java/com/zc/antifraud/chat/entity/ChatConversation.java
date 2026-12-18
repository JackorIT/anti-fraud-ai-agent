package com.zc.antifraud.chat.entity;

import lombok.Data;

import java.time.Instant;

/**
 * 会话表 chat_conversation
 */
@Data
public class ChatConversation {

    private String id;

    private Long userId;

    private String agentType;

    private String mode;

    private String title;

    private Instant createdAt;

    private Instant updatedAt;
}
