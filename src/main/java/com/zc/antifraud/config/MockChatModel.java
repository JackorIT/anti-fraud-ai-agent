package com.zc.antifraud.config;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * 演示模式专用的大模型（app.mock-mode=true 时生效），不调用任何真实 AI 服务
 */
@Component
@ConditionalOnProperty(name = "app.mock-mode", havingValue = "true")
public class MockChatModel implements ChatModel {

    private static final String ANTI_FRAUD_CONSULTANT_REPLY = """
            您好，我是反诈 AI 知识顾问。

            根据您描述的情况，请注意以下要点：

            1. 【三不原则】不轻信、不转账、不泄露验证码；
            2. 公检法机关不会通过电话要求转账到「安全账户」；
            3. 凡是要求先垫付、刷流水、缴纳保证金的「兼职」，均为刷单诈骗；
            4. 如已转账，请立即联系银行止付并拨打 110 或 96110。

            如需更精准分析，请补充：对方如何联系您、是否要求转账、转账金额及方式。

            （演示模式：配置 dashscope api-key 或 Ollama 后可接入真实大模型）
            """;

    private static final List<String> ANTI_FRAUD_AGENT_STEPS = List.of(
            "【思考】分析用户描述的诈骗场景，初步判断为电信网络诈骗风险。",
            "【行动】检索反诈知识库：匹配到「冒充客服/公检法/刷单返利」等常见类型。",
            "【行动】风险评估：当前场景风险等级为「高」，建议立即停止一切转账操作。",
            "【行动】生成处置建议：① 保留聊天/通话/转账证据；② 拨打 96110 核实；③ 向公安机关报案。",
            "【完成】反诈分析任务已完成。请记住：陌生来电不轻信，转账之前先核实。"
    );

    @Override
    public ChatResponse call(Prompt prompt) {
        String userText = extractUserText(prompt);
        String responseText = buildConsultantReply(userText);
        return buildResponse(responseText);
    }

    @Override
    public Flux<ChatResponse> stream(Prompt prompt) {
        String userText = extractUserText(prompt);
        String responseText = buildConsultantReply(userText);
        List<String> chunks = splitToChunks(responseText, 8);
        List<ChatResponse> responses = new ArrayList<>();
        for (String chunk : chunks) {
            responses.add(buildResponse(chunk));
        }
        return Flux.fromIterable(responses).delayElements(Duration.ofMillis(50));
    }

    private String extractUserText(Prompt prompt) {
        return prompt.getInstructions().stream()
                .filter(m -> "user".equalsIgnoreCase(m.getMessageType().getValue()))
                .reduce((first, second) -> second)
                .map(m -> m.getText() != null ? m.getText() : "")
                .orElse("");
    }

    private String buildConsultantReply(String userText) {
        if (userText.contains("刷单") || userText.contains("兼职")) {
            return "【反诈提醒】您描述的场景高度疑似「刷单返利诈骗」。\n\n"
                    + "刷单本身违法，凡是要求垫付资金的均为诈骗。\n"
                    + "请立即停止转账，保留证据并拨打 96110 咨询。\n\n"
                    + "（演示模式：配置真实 AI 服务后可获得更详细分析）";
        }
        if (userText.contains("警察") || userText.contains("公安") || userText.contains("安全账户")) {
            return "【反诈提醒】您描述的场景高度疑似「冒充公检法诈骗」。\n\n"
                    + "公检法机关不会通过电话办案，不存在「安全账户」。\n"
                    + "请立即挂断电话，拨打 110 核实，切勿转账。\n\n"
                    + "（演示模式：配置真实 AI 服务后可获得更详细分析）";
        }
        if (userText.contains("投资") || userText.contains("理财")) {
            return "【反诈提醒】您描述的场景需警惕「虚假投资诈骗」。\n\n"
                    + "「稳赚不赔」「导师带单」均为典型话术。\n"
                    + "请通过正规金融机构投资，不向私人账户转账。\n\n"
                    + "（演示模式：配置真实 AI 服务后可获得更详细分析）";
        }
        return ANTI_FRAUD_CONSULTANT_REPLY;
    }

    private ChatResponse buildResponse(String text) {
        AssistantMessage assistantMessage = new AssistantMessage(text);
        Generation generation = new Generation(assistantMessage);
        return new ChatResponse(List.of(generation));
    }

    private List<String> splitToChunks(String text, int chunkSize) {
        List<String> chunks = new ArrayList<>();
        for (int i = 0; i < text.length(); i += chunkSize) {
            chunks.add(text.substring(i, Math.min(i + chunkSize, text.length())));
        }
        return chunks;
    }

    public static List<String> getAgentDemoSteps() {
        return ANTI_FRAUD_AGENT_STEPS;
    }
}
