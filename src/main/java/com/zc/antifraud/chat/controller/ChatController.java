package com.zc.antifraud.chat.controller;

import com.zc.antifraud.auth.AuthContext;
import com.zc.antifraud.chat.vo.ChatMessageRecord;
import com.zc.antifraud.chat.vo.Conversation;
import com.zc.antifraud.chat.service.ChatHistoryService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 历史会话接口（均需登录，只能操作当前用户自己的会话）
 */
@RestController
@RequestMapping("/chat/conversations")
public class ChatController {

    @Resource
    private ChatHistoryService chatHistoryService;

    /**
     * 当前用户的会话列表
     *
     * @param agentType 按应用筛选：consultant（知识顾问）/ super_agent（超级智能体），不传则返回全部
     */
    @GetMapping
    public List<Conversation> listConversations(@RequestParam(required = false) String agentType) {
        return chatHistoryService.listConversations(AuthContext.requireUserId(), agentType);
    }

    /**
     * 某个会话的全部消息
     */
    @GetMapping("/{conversationId}/messages")
    public List<ChatMessageRecord> listMessages(@PathVariable String conversationId) {
        return chatHistoryService.listMessages(conversationId, AuthContext.requireUserId());
    }

    /**
     * 删除会话及其全部消息
     */
    @DeleteMapping("/{conversationId}")
    public boolean deleteConversation(@PathVariable String conversationId) {
        chatHistoryService.deleteConversation(conversationId, AuthContext.requireUserId());
        return true;
    }
}
