package com.zc.antifraud.chat.entity;

import lombok.Data;

import java.time.Instant;

/**
 * 会话消息表 chat_message
 */
@Data
public class ChatMessage {

    private Long id;

    private String conversationId;

    private String role;

    private String content;

    private Instant createdAt;
}
