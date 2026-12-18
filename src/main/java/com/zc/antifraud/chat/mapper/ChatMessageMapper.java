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

    int insert(ChatMessage message);

    List<ChatMessage> selectByConversation(@Param("conversationId") String conversationId);

    int deleteByConversation(@Param("conversationId") String conversationId);
}
