package com.zc.antifraud.chat.mapper;

import com.zc.antifraud.chat.entity.ChatMessage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 会话消息表数据访问
 */
@Mapper
public interface ChatMessageMapper {

    /**
     * 插入一条会话消息（用户消息或 AI 回复）
     *
     * @param message 消息内容
     * @return 影响行数
     */
    int insert(ChatMessage message);

    /**
     * 按发送顺序查询某个会话的全部消息
     *
     * @param conversationId 会话 ID
     * @return 消息列表
     */
    List<ChatMessage> selectByConversation(@Param("conversationId") String conversationId);

    /**
     * 删除某个会话下的全部消息，通常在删除会话时一并调用
     *
     * @param conversationId 会话 ID
     * @return 影响行数
     */
    int deleteByConversation(@Param("conversationId") String conversationId);
}
