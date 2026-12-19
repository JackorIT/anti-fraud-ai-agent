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

    /**
     * 查询会话归属用户 ID
     *
     * @param id 会话 ID
     * @return 用户 ID，会话不存在时返回 null
     */
    Long selectOwnerId(@Param("id") String id);

    /**
     * 新建会话
     *
     * @param conversation 会话信息
     * @return 影响行数
     */
    int insert(ChatConversation conversation);

    /**
     * 更新会话本次使用的对话模式，并刷新更新时间
     *
     * @param id   会话 ID
     * @param mode 对话模式（chat / rag / agent）
     * @return 影响行数
     */
    int updateMode(@Param("id") String id, @Param("mode") String mode);

    /**
     * 在会话标题为空时，用第一条用户消息设置标题，并刷新更新时间
     *
     * @param id    会话 ID
     * @param title 作为标题的用户消息片段
     * @return 影响行数
     */
    int updateTitleIfBlank(@Param("id") String id, @Param("title") String title);

    /**
     * 只刷新会话更新时间，用于消息保存后把会话排到列表前面
     *
     * @param id 会话 ID
     * @return 影响行数
     */
    int touchUpdatedAt(@Param("id") String id);

    /**
     * 根据会话 ID 删除会话
     *
     * @param id 会话 ID
     * @return 影响行数
     */
    int deleteById(@Param("id") String id);

    /**
     * 查询指定用户的会话列表，按更新时间倒序，最多返回 200 条
     *
     * @param userId    用户 ID
     * @param agentType 应用类型（consultant / super_agent），为空时查询全部
     * @return 会话列表
     */
    List<ChatConversation> selectByUser(@Param("userId") long userId, @Param("agentType") String agentType);
}
