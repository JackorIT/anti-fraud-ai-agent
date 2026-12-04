package com.zc.antifraud.controller;

import com.zc.antifraud.agent.AntiFraudManus;
import com.zc.antifraud.app.AntiFraudApp;
import com.zc.antifraud.config.MockChatModel;
import jakarta.annotation.Resource;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.publisher.Flux;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * 反诈 AI 超级智能体接口
 */
@RestController
@RequestMapping("/ai")
public class AiController {

    @Resource
    private AntiFraudApp antiFraudApp;

    @Resource
    private ToolCallback[] allTools;

    @Resource
    private ChatModel chatModel;

    // ==================== 反诈 AI 知识顾问 ====================

    /**
     * 反诈 AI 知识顾问 - 同步对话
     *
     * @param message 用户输入的消息
     * @param chatId  会话 ID
     * @return AI 回复内容
     */
    @GetMapping("/anti_fraud/chat/sync")
    public String doChatWithAntiFraudSync(@RequestParam String message, @RequestParam(defaultValue = "default") String chatId) {
        return antiFraudApp.doChat(message, chatId);
    }

    /**
     * 反诈 AI 知识顾问 - SSE 流式对话
     *
     * @param message 用户输入的消息
     * @param chatId  会话 ID
     * @return 流式返回的 AI 回复内容
     */
    @GetMapping(value = "/anti_fraud/chat/sse", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> doChatWithAntiFraudSSE(@RequestParam String message, @RequestParam(defaultValue = "default") String chatId) {
        return antiFraudApp.doChatByStream(message, chatId);
    }

    /**
     * 反诈 AI 知识顾问 - RAG 知识库流式对话
     *
     * @param message 用户输入的消息
     * @param chatId  会话 ID
     * @return 流式返回的 RAG 增强回复内容
     */
    @GetMapping(value = "/anti_fraud/chat/rag/sse", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> doChatWithAntiFraudRagSSE(@RequestParam String message, @RequestParam(defaultValue = "default") String chatId) {
        return antiFraudApp.doChatWithRagStream(message, chatId);
    }

    /**
     * 反诈 AI 知识顾问 - RAG 知识库同步对话
     *
     * @param message 用户输入的消息
     * @param chatId  会话 ID
     * @return RAG 增强后的回复内容
     */
    @GetMapping("/anti_fraud/chat/rag")
    public String doChatWithAntiFraudRag(@RequestParam String message, @RequestParam(defaultValue = "default") String chatId) {
        return antiFraudApp.doChatWithRag(message, chatId);
    }

    /**
     * 反诈 AI 知识顾问 - 生成结构化反诈报告
     *
     * @param message 用户输入的消息
     * @param chatId  会话 ID
     * @return 反诈报告对象
     */
    @GetMapping("/anti_fraud/chat/report")
    public AntiFraudApp.AntiFraudReport doChatWithAntiFraudReport(@RequestParam String message, @RequestParam(defaultValue = "default") String chatId) {
        return antiFraudApp.doChatWithReport(message, chatId);
    }

    /**
     * 反诈 AI 知识顾问 - 使用 ServerSentEvent 推送流式数据
     *
     * @param message 用户输入的消息
     * @param chatId  会话 ID
     * @return ServerSentEvent 流式数据
     */
    @GetMapping(value = "/anti_fraud/chat/server_sent_event")
    public Flux<ServerSentEvent<String>> doChatWithAntiFraudServerSentEvent(@RequestParam String message, @RequestParam(defaultValue = "default") String chatId) {
        return antiFraudApp.doChatByStream(message, chatId)
                .map(chunk -> ServerSentEvent.<String>builder().data(chunk).build());
    }

    /**
     * 反诈 AI 知识顾问 - 使用 SseEmitter 推送流式数据
     *
     * @param message 用户输入的消息
     * @param chatId  会话 ID
     * @return SseEmitter 流式推送对象
     */
    @GetMapping(value = "/anti_fraud/chat/sse_emitter")
    public SseEmitter doChatWithAntiFraudSseEmitter(@RequestParam String message, @RequestParam(defaultValue = "default") String chatId) {
        SseEmitter sseEmitter = new SseEmitter(180000L);
        antiFraudApp.doChatByStream(message, chatId)
                .subscribe(chunk -> {
                    try {
                        sseEmitter.send(chunk);
                    } catch (IOException e) {
                        sseEmitter.completeWithError(e);
                    }
                }, sseEmitter::completeWithError, sseEmitter::complete);
        return sseEmitter;
    }

    // ==================== 反诈 AI 超级智能体（ReAct + Tool Calling） ====================

    /**
     * 反诈 AI 超级智能体 - 流式对话（ReAct + Tool Calling）
     * <p>
     * 当使用 MockChatModel 时，返回模拟的演示步骤；
     * 否则创建 AntiFraudManus 实例执行真实的智能体流程。
     *
     * @param message 用户输入的消息
     * @return SseEmitter 流式推送对象
     */
    @GetMapping("/anti_fraud/manus/chat")
    public SseEmitter doChatWithAntiFraudManus(String message) {
        if (chatModel instanceof MockChatModel) {
            return runMockAntiFraudManusStream(message);
        }
        AntiFraudManus antiFraudManus = new AntiFraudManus(allTools, chatModel);
        return antiFraudManus.runStream(message);
    }

    /**
     * 模拟反诈超级智能体的流式输出（用于无真实 AI 服务时的演示）
     *
     * @param message 用户输入的消息
     * @return SseEmitter 流式推送对象
     */
    private SseEmitter runMockAntiFraudManusStream(String message) {
        SseEmitter sseEmitter = new SseEmitter(180000L);
        CompletableFuture.runAsync(() -> {
            try {
                sseEmitter.send("【用户诉求】" + message);
                Thread.sleep(300);
                List<String> steps = MockChatModel.getAgentDemoSteps();
                for (int i = 0; i < steps.size(); i++) {
                    sseEmitter.send("Step " + (i + 1) + ": " + steps.get(i));
                    Thread.sleep(500);
                }
                sseEmitter.send("【完成】反诈超级智能体分析结束。配置真实 AI 服务后可启用完整 ReAct + Tool Calling 能力。");
                sseEmitter.complete();
            } catch (Exception e) {
                sseEmitter.completeWithError(e);
            }
        });
        return sseEmitter;
    }
}
