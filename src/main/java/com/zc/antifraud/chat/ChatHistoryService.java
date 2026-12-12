package com.zc.antifraud.chat;



import cn.hutool.core.util.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 会话与消息记录：按用户保存对话内容，用户重新登录后可以查看历史会话
 */
@Service
@Slf4j
public class ChatHistoryService {

    private static final int TITLE_MAX_LENGTH = 30;

    private static final int MAX_CONVERSATIONS = 200;

    private final JdbcTemplate jdbcTemplate;

    public ChatHistoryService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * 确认会话归属：会话不存在时为当前用户创建；会话属于其他用户时拒绝访问
     *
     * @param conversationId 会话 ID
     * @param mode           对话模式（chat / rag），会话已存在时更新为本次使用的模式
     */
    public void ensureConversation(String conversationId, long userId, String agentType, String mode) {
        if (StrUtil.isBlank(conversationId) || conversationId.length() > 64) {
            throw new IllegalArgumentException("会话 ID 不能为空且长度不能超过 64");
        }
        if (findOwnerId(conversationId) == null) {
            try {
                jdbcTemplate.update(
                        "INSERT INTO chat_conversation (id, user_id, agent_type, mode) VALUES (?, ?, ?, ?)",
                        conversationId, userId, agentType, mode);
                return;
            } catch (DuplicateKeyException e) {
                // 并发请求已创建该会话，继续校验归属
                if (findOwnerId(conversationId) == null) {
                    throw e;
                }
            }
        }
        requireOwned(conversationId, userId);
        jdbcTemplate.update("UPDATE chat_conversation SET mode = ?, updated_at = now() WHERE id = ?", mode, conversationId);
    }

    public String getConversationTitle(String conversationId, long userId) {
        requireOwned(conversationId, userId);
        return jdbcTemplate.queryForObject("SELECT title FROM chat_conversation WHERE id = ?", String.class, conversationId);
    }

    /**
     * 把流式对话的内容记录到会话中：订阅时保存用户消息，流结束后保存完整的 AI 回复（出错时保存已收到的部分）
     *
     * @param userMessage 用户发送的原始消息
     * @param stream      AI 回复的流
     * @return 原样的流，内容不变
     */
    public Flux<String> recordStream(String conversationId, String userMessage, Flux<String> stream) {
        StringBuilder answer = new StringBuilder();
        AtomicBoolean saved = new AtomicBoolean();
        Runnable saveAnswer = () -> {
            // 流正常结束、出错、被取消只保存一次
            if (saved.compareAndSet(false, true) && !answer.isEmpty()) {
                appendAssistantMessage(conversationId, answer.toString());
            }
        };
        return stream
                .doOnSubscribe(subscription -> appendUserMessage(conversationId, userMessage))
                .doOnNext(answer::append)
                .doOnComplete(saveAnswer)
                .doOnError(error -> saveAnswer.run())
                .doOnCancel(saveAnswer::run);
    }

    /**
     * 保存一条用户消息，并把该会话的第一条用户消息作为会话标题
     */
    public void appendUserMessage(String conversationId, String content) {
        saveSafely(() -> {
            jdbcTemplate.update(
                    "INSERT INTO chat_message (conversation_id, role, content) VALUES (?, 'user', ?)",
                    conversationId, content);
            jdbcTemplate.update(
                    "UPDATE chat_conversation SET title = COALESCE(NULLIF(title, ''), ?), updated_at = now() WHERE id = ?",
                    StrUtil.maxLength(StrUtil.trim(content), TITLE_MAX_LENGTH), conversationId);
        });
    }

    /**
     * 保存一条 AI 消息
     */
    public void appendAssistantMessage(String conversationId, String content) {
        if (StrUtil.isBlank(content)) {
            return;
        }
        saveSafely(() -> {
            jdbcTemplate.update(
                    "INSERT INTO chat_message (conversation_id, role, content) VALUES (?, 'assistant', ?)",
                    conversationId, content);
            jdbcTemplate.update("UPDATE chat_conversation SET updated_at = now() WHERE id = ?", conversationId);
        });
    }

    /**
     * 当前用户的会话列表（最近使用的在前）
     *
     * @param agentType 只看某个应用的会话，为空时返回全部
     */
    public List<Conversation> listConversations(long userId, String agentType) {
        return jdbcTemplate.query(
                "SELECT id, title, agent_type, mode, created_at, updated_at FROM chat_conversation "
                        + "WHERE user_id = ? AND (? IS NULL OR agent_type = ?) "
                        + "ORDER BY updated_at DESC LIMIT " + MAX_CONVERSATIONS,
                (rs, rowNum) -> new Conversation(
                        rs.getString("id"), rs.getString("title"), rs.getString("agent_type"), rs.getString("mode"),
                        rs.getTimestamp("created_at").toInstant(), rs.getTimestamp("updated_at").toInstant()),
                userId, StrUtil.emptyToNull(agentType), StrUtil.emptyToNull(agentType));
    }

    /**
     * 某个会话的全部消息（按发送顺序）
     */
    public List<ChatMessageRecord> listMessages(String conversationId, long userId) {
        requireOwned(conversationId, userId);
        return jdbcTemplate.query(
                "SELECT id, role, content, created_at FROM chat_message WHERE conversation_id = ? ORDER BY id",
                (rs, rowNum) -> new ChatMessageRecord(
                        rs.getLong("id"), rs.getString("role"), rs.getString("content"), rs.getTimestamp("created_at").toInstant()),
                conversationId);
    }

    /**
     * 删除会话及其全部消息
     */
    public void deleteConversation(String conversationId, long userId) {
        requireOwned(conversationId, userId);
        jdbcTemplate.update("DELETE FROM chat_message WHERE conversation_id = ?", conversationId);
        jdbcTemplate.update("DELETE FROM chat_conversation WHERE id = ?", conversationId);
    }

    private Long findOwnerId(String conversationId) {
        List<Long> ownerIds = jdbcTemplate.query(
                "SELECT user_id FROM chat_conversation WHERE id = ?", (rs, rowNum) -> rs.getLong(1), conversationId);
        return ownerIds.isEmpty() ? null : ownerIds.get(0);
    }

    /**
     * 会话不存在或不属于当前用户时，统一按不存在处理，避免泄露其他用户的会话是否存在
     */
    private void requireOwned(String conversationId, long userId) {
        Long ownerId = findOwnerId(conversationId);
        if (ownerId == null || ownerId != userId) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "会话不存在");
        }
    }

    /**
     * 记录失败只影响历史保存，不应打断正在进行的对话
     */
    private void saveSafely(Runnable saveAction) {
        try {
            saveAction.run();
        } catch (Exception e) {
            log.error("保存会话记录失败", e);
        }
    }
}
