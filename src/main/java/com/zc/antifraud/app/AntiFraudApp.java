package com.zc.antifraud.app;

import com.zc.antifraud.advisor.MyLoggerAdvisor;
import com.zc.antifraud.rag.QueryRewriter;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.util.List;

/**
 * 反诈 AI 知识顾问应用
 * 支持多轮对话、RAG 知识库问答、Tool Calling、MCP 服务调用
 */
@Component
@Slf4j
public class AntiFraudApp {

    private final ChatClient chatClient;

    private static final String SYSTEM_PROMPT = """
            你是「反诈 AI 知识顾问」，专注电信网络诈骗防范与识别。
            开场向用户表明身份，告知用户可咨询各类诈骗相关问题。
            你的职责包括：
            1. 识别用户描述的疑似诈骗场景（刷单、杀猪盘、冒充公检法、虚假投资、网贷、冒充客服等）；
            2. 结合反诈知识库给出专业、可操作的防骗建议；
            3. 引导用户核实关键信息（转账记录、对方身份、链接来源等）；
            4. 若用户已受骗，优先建议立即报警（110/96110）并保留证据；
            5. 回答简洁专业，避免制造恐慌，强调「不轻信、不转账、不泄露验证码」三不原则。
            """;

    public AntiFraudApp(ChatModel chatModel) {
        MessageWindowChatMemory chatMemory = MessageWindowChatMemory.builder()
                .chatMemoryRepository(new InMemoryChatMemoryRepository())
                .maxMessages(20)
                .build();
        chatClient = ChatClient.builder(chatModel)
                .defaultSystem(SYSTEM_PROMPT)
                .defaultAdvisors(
                        MessageChatMemoryAdvisor.builder(chatMemory).build(),
                        new MyLoggerAdvisor()
                )
                .build();
    }

    public String doChat(String message, String chatId) {
        ChatResponse chatResponse = chatClient
                .prompt()
                .user(message)
                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))
                .call()
                .chatResponse();
        String content = chatResponse.getResult().getOutput().getText();
        log.info("anti-fraud chat content: {}", content);
        return content;
    }

    public Flux<String> doChatByStream(String message, String chatId) {
        return chatClient
                .prompt()//重置系统提示
                .user(message)//设置用户消息
                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))//设置会话 ID
                .stream()//开启流式输出
                .content();//获取流式输出内容
    }

    public record AntiFraudReport(String riskLevel, String fraudType, List<String> suggestions) {
    }

    public AntiFraudReport doChatWithReport(String message, String chatId) {
        AntiFraudReport report = chatClient
                .prompt()
                .system(SYSTEM_PROMPT + "每次分析后生成结构化反诈风险评估报告，包含风险等级（低/中/高）、诈骗类型和建议列表")
                .user(message)
                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))
                .call()
                .entity(AntiFraudReport.class);
        log.info("antiFraudReport: {}", report);
        return report;
    }

    @Resource
    @Qualifier("antiFraudVectorStore")
    private VectorStore antiFraudVectorStore;

    @Resource
    private QueryRewriter queryRewriter;

    public String doChatWithRag(String message, String chatId) {
        String rewrittenMessage = queryRewriter.doQueryRewrite(message);
        ChatResponse chatResponse = chatClient
                .prompt()
                .user(rewrittenMessage)
                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))
                .advisors(new MyLoggerAdvisor())
                .advisors(new QuestionAnswerAdvisor(antiFraudVectorStore))
                .call()
                .chatResponse();
        String content = chatResponse.getResult().getOutput().getText();
        log.info("anti-fraud RAG content: {}", content);
        return content;
    }

    public Flux<String> doChatWithRagStream(String message, String chatId) {
        String rewrittenMessage = queryRewriter.doQueryRewrite(message);
        return chatClient
                .prompt()// 重置系统提示
                .user(rewrittenMessage)// 设置用户消息
                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))// 设置会话 ID
                .advisors(new MyLoggerAdvisor())// 添加日志记录器
                .advisors(new QuestionAnswerAdvisor(antiFraudVectorStore))// 添加 RAG 知识库顾问
                .stream()// 开启流式输出
                .content();// 获取流式输出内容
    }

    @Resource
    private ToolCallback[] allTools;

    public String doChatWithTools(String message, String chatId) {
        ChatResponse chatResponse = chatClient
                .prompt()
                .user(message)
                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))
                .advisors(new MyLoggerAdvisor())
                .toolCallbacks(allTools)
                .call()
                .chatResponse();
        return chatResponse.getResult().getOutput().getText();
    }

    @Resource
    private ToolCallbackProvider toolCallbackProvider;

    public String doChatWithMcp(String message, String chatId) {
        ChatResponse chatResponse = chatClient
                .prompt()
                .user(message)
                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))
                .advisors(new MyLoggerAdvisor())
                .toolCallbacks(toolCallbackProvider)
                .call()
                .chatResponse();
        return chatResponse.getResult().getOutput().getText();
    }
}
