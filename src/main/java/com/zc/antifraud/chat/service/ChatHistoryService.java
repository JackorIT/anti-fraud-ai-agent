package com.zc.antifraud.chat.service;

import cn.hutool.core.util.StrUtil;
import com.zc.antifraud.chat.vo.ChatMessageRecord;
import com.zc.antifraud.chat.vo.Conversation;
import com.zc.antifraud.chat.entity.ChatConversation;
import com.zc.antifraud.chat.entity.ChatMessage;
import com.zc.antifraud.chat.mapper.ChatConversationMapper;
import com.zc.antifraud.chat.mapper.ChatMessageMapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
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

    @Resource
    private ChatConversationMapper chatConversationMapper;

    @Resource
    private ChatMessageMapper chatMessageMapper;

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
        if (chatConversationMapper.selectOwnerId(conversationId) == null) {
            ChatConversation conversation = new ChatConversation();
            conversation.setId(conversationId);
            conversation.setUserId(userId);
            conversation.setAgentType(agentType);
            conversation.setMode(mode);
            try {
                // 新增会话
                chatConversationMapper.insert(conversation);
                return;
            } catch (DuplicateKeyException e) {
                // 并发请求已创建该会话，继续校验归属
                if (chatConversationMapper.selectOwnerId(conversationId) == null) {
                    throw e;
                }
            }
        }
        //会话不存在或不属于当前用户时，统一按不存在处理，避免泄露其他用户的会话是否存在
        requireOwned(conversationId, userId);
        //更新会话本次使用的对话模式，并刷新更新时间
        chatConversationMapper.updateMode(conversationId, mode);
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
            ChatMessage message = new ChatMessage();
            message.setConversationId(conversationId);
            message.setRole("user");
            message.setContent(content);
            chatMessageMapper.insert(message);
            chatConversationMapper.updateTitleIfBlank(conversationId,
                    StrUtil.maxLength(StrUtil.trim(content), TITLE_MAX_LENGTH));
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
            ChatMessage message = new ChatMessage();
            message.setConversationId(conversationId);
            message.setRole("assistant");
            message.setContent(content);
            chatMessageMapper.insert(message);
            chatConversationMapper.touchUpdatedAt(conversationId);
        });
    }

    /**
     * 当前用户的会话列表（最近使用的在前）
     *
     * @param agentType 只看某个应用的会话，为空时返回全部
     */
    public List<Conversation> listConversations(long userId, String agentType) {
        String normalizedAgentType = StrUtil.isBlank(agentType) ? null : agentType.trim();
        return chatConversationMapper.selectByUser(userId, normalizedAgentType).stream()
                .map(item -> new Conversation(item.getId(), item.getTitle(), item.getAgentType(), item.getMode(),
                        item.getCreatedAt(), item.getUpdatedAt()))
                .toList();
    }

    /**
     * 某个会话的全部消息（按发送顺序）
     */
    public List<ChatMessageRecord> listMessages(String conversationId, long userId) {
        requireOwned(conversationId, userId);
        return chatMessageMapper.selectByConversation(conversationId).stream()
                .map(item -> new ChatMessageRecord(item.getId(), item.getRole(), item.getContent(), item.getCreatedAt()))
                .toList();
    }

    /**
     * 删除会话及其全部消息
     */
    public void deleteConversation(String conversationId, long userId) {
        requireOwned(conversationId, userId);
        chatMessageMapper.deleteByConversation(conversationId);
        chatConversationMapper.deleteById(conversationId);
    }

    /**
     * 会话不存在或不属于当前用户时，统一按不存在处理，避免泄露其他用户的会话是否存在
     */
    private void requireOwned(String conversationId, long userId) {
        Long ownerId = chatConversationMapper.selectOwnerId(conversationId);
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
