package com.zc.antifraud.chat.mapper;

import com.zc.antifraud.chat.entity.ChatConversation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 会话表数据访问
 */
@Mapper
public interface ChatConversationMapper {

    Long selectOwnerId(@Param("id") String id);

    int insert(ChatConversation conversation);

    int updateMode(@Param("id") String id, @Param("mode") String mode);

    int updateTitleIfBlank(@Param("id") String id, @Param("title") String title);

    int touchUpdatedAt(@Param("id") String id);

    int deleteById(@Param("id") String id);

    List<ChatConversation> selectByUser(@Param("userId") long userId, @Param("agentType") String agentType);
}
