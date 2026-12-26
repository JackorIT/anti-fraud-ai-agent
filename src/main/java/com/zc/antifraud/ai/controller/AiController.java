package com.zc.antifraud.ai.controller;

import com.zc.antifraud.agent.AntiFraudManus;
import com.zc.antifraud.app.AntiFraudApp;
import com.zc.antifraud.auth.AuthContext;
import com.zc.antifraud.chat.service.ChatHistoryService;
import com.zc.antifraud.config.MockChatModel;
import com.zc.antifraud.security.GuardResult;
import com.zc.antifraud.security.PromptInjectionGuard;
import com.zc.antifraud.security.SensitiveDataMasker;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.publisher.Flux;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * 反诈 AI 超级智能体接口
 * <p>
 * 接口均需登录（由 {@link com.zc.antifraud.auth.AuthInterceptor} 校验）。
 * 对话内容保存到当前登录用户的会话记录中：请求开始时确认会话归属并保存用户消息，回复结束后保存 AI 回复。
 */
@Slf4j
@RestController
@RequestMapping("/ai")
public class AiController {

    // 会话所属应用（与 chat_conversation.agent_type 对应）
    private static final String CONSULTANT = "consultant";

    private static final String SUPER_AGENT = "super_agent";

    @Resource
    private AntiFraudApp antiFraudApp;

    @Resource
    private ToolCallback[] allTools;

    @Resource
    private ChatModel chatModel;

    @Resource
    private ChatHistoryService chatHistoryService;

    @Resource
    private PromptInjectionGuard promptInjectionGuard;

    @Resource
    private SensitiveDataMasker sensitiveDataMasker;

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
        //安全护栏：拦截疑似提示词注入或越权指令
        checkUserInput(message);
        //确认知识顾问会话归属于当前登录用户，并记录本次使用的对话模式
        prepareConsultantConversation(chatId, "chat");
        //保存一条用户消息，并把该会话的第一条用户消息作为会话标题
        chatHistoryService.appendUserMessage(chatId, message);
        //对话聊天，输出前对手机号等敏感信息脱敏
        String answer = sensitiveDataMasker.mask(antiFraudApp.doChat(message, chatId));
        //保存一条 AI 消息
        chatHistoryService.appendAssistantMessage(chatId, answer);
        return answer;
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
        //安全护栏：拦截疑似提示词注入或越权指令
        checkUserInput(message);
        //确认知识顾问会话归属于当前登录用户，并记录本次使用的对话模式
        prepareConsultantConversation(chatId, "chat");
        //把流式对话的内容记录到会话中：订阅时保存用户消息，流结束后保存完整的 AI 回复（出错时保存已收到的部分）
        //每段输出先脱敏再记录和推送
        return chatHistoryService.recordStream(chatId, message,
                antiFraudApp.doChatByStream(message, chatId).map(sensitiveDataMasker::mask));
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
        //安全护栏：拦截疑似提示词注入或越权指令
        checkUserInput(message);
        //确认知识顾问会话归属于当前登录用户，并记录本次使用的对话模式
        prepareConsultantConversation(chatId, "rag");
        //把流式对话的内容记录到会话中：订阅时保存用户消息，流结束后保存完整的 AI 回复（出错时保存已收到的部分）
        //每段输出先脱敏再记录和推送
        return chatHistoryService.recordStream(chatId, message,
                antiFraudApp.doChatWithRagStream(message, chatId).map(sensitiveDataMasker::mask));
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
        //安全护栏：拦截疑似提示词注入或越权指令
        checkUserInput(message);
        prepareConsultantConversation(chatId, "rag");// 确认知识顾问会话归属于当前登录用户，并记录本次使用的对话模式
        chatHistoryService.appendUserMessage(chatId, message);//保存一条用户消息，并把该会话的第一条用户消息作为会话标题
        String answer = sensitiveDataMasker.mask(antiFraudApp.doChatWithRag(message, chatId));//执行 RAG 增强对话并对输出脱敏
        chatHistoryService.appendAssistantMessage(chatId, answer);//保存本次 AI 回复
        return answer;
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
        //安全护栏：拦截疑似提示词注入或越权指令
        checkUserInput(message);
        // 报告是结构化对象，不写入会话记录；这里只确认会话归属，防止引用其他用户的会话
        prepareConsultantConversation(chatId, "chat");
        //对话聊天和报告
        AntiFraudApp.AntiFraudReport report = antiFraudApp.doChatWithReport(message, chatId);
        if (report == null) {
            return null;
        }
        //建议列表中可能包含用户提供的号码等敏感信息，返回前统一脱敏
        List<String> maskedSuggestions = report.suggestions() == null
                ? null : report.suggestions().stream().map(sensitiveDataMasker::mask).toList();
        return new AntiFraudApp.AntiFraudReport(report.riskLevel(), report.fraudType(), maskedSuggestions);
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
        //安全护栏：拦截疑似提示词注入或越权指令
        checkUserInput(message);
        //确认知识顾问会话归属于当前登录用户，并记录本次使用的对话模式
        prepareConsultantConversation(chatId, "chat");
        //把流式对话的内容记录到会话中：订阅时保存用户消息，流结束后保存完整的 AI 回复（出错时保存已收到的部分）
        //每段输出先脱敏再记录和推送
        return chatHistoryService.recordStream(chatId, message,
                        antiFraudApp.doChatByStream(message, chatId).map(sensitiveDataMasker::mask))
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
        //安全护栏：拦截疑似提示词注入或越权指令
        checkUserInput(message);
        prepareConsultantConversation(chatId, "chat");//确认知识顾问会话归属于当前登录用户，并记录本次使用的对话模式
        SseEmitter sseEmitter = new SseEmitter(180000L);
        //记录会话流式输出，每段输出先脱敏再记录和推送
        chatHistoryService.recordStream(chatId, message,
                        antiFraudApp.doChatByStream(message, chatId).map(sensitiveDataMasker::mask))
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
     * @param chatId  会话 ID
     * @return SseEmitter 流式推送对象
     */
    @GetMapping("/anti_fraud/manus/chat")
    public SseEmitter doChatWithAntiFraudManus(@RequestParam String message, @RequestParam(defaultValue = "default") String chatId) {
        //安全护栏：拦截疑似提示词注入或越权指令
        checkUserInput(message);
        chatHistoryService.ensureConversation(chatId, AuthContext.requireUserId(), SUPER_AGENT, "agent");//确认超级智能体会话归属于当前登录用户，并记录本次使用的对话模式
        chatHistoryService.appendUserMessage(chatId, message);//保存一条用户消息，并把该会话的第一条用户消息作为会话标题
        Consumer<String> recorder = chunk -> chatHistoryService.appendAssistantMessage(chatId, chunk);//保存一条 AI 消息
        if (chatModel instanceof MockChatModel) {
            return runMockAntiFraudManusStream(message, recorder);
        }
        AntiFraudManus antiFraudManus = new AntiFraudManus(allTools, chatModel);
        //运行代理（流式输出），每段内容先脱敏，再交给 onChunk 保存并推送给客户端
        return antiFraudManus.runStream(message, recorder, sensitiveDataMasker::mask);
    }

    /**
     * 模拟反诈超级智能体的流式输出（用于无真实 AI 服务时的演示）
     *
     * @param message  用户输入的消息
     * @param recorder 每段输出的记录回调
     * @return SseEmitter 流式推送对象
     */
    private SseEmitter runMockAntiFraudManusStream(String message, Consumer<String> recorder) {
        SseEmitter sseEmitter = new SseEmitter(180000L);
        CompletableFuture.runAsync(() -> {
            try {
                String echo = sensitiveDataMasker.mask("【用户诉求】" + message);
                sseEmitter.send(echo);
                recorder.accept(echo);
                Thread.sleep(300);
                List<String> steps = MockChatModel.getAgentDemoSteps();
                for (int i = 0; i < steps.size(); i++) {
                    String step = sensitiveDataMasker.mask("Step " + (i + 1) + ": " + steps.get(i));
                    sseEmitter.send(step);
                    recorder.accept(step);
                    Thread.sleep(500);
                }
                String finish = "【完成】反诈超级智能体分析结束。配置真实 AI 服务后可启用完整 ReAct + Tool Calling 能力。";
                sseEmitter.send(finish);
                recorder.accept(finish);
                sseEmitter.complete();
            } catch (Exception e) {
                sseEmitter.completeWithError(e);
            }
        });
        return sseEmitter;
    }

    /**
     * 输入安全护栏：命中提示词注入/越权规则时直接拒绝请求，不调用模型也不写入会话记录
     *
     * @param message 用户输入的消息
     */
    private void checkUserInput(String message) {
        GuardResult guardResult = promptInjectionGuard.inspect(message);
        if (guardResult.blocked()) {
            log.warn("安全护栏拦截输入：userId={}，规则={}，说明={}",
                    AuthContext.getUserId(), guardResult.rule(), guardResult.reason());
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "输入包含疑似提示词注入或越权指令，已被安全护栏拦截");
        }
    }

    /**
     * 确认知识顾问会话归属于当前登录用户，并记录本次使用的对话模式
     */
    private void prepareConsultantConversation(String chatId, String mode) {
        chatHistoryService.ensureConversation(chatId, AuthContext.requireUserId(), CONSULTANT, mode);
    }
}
