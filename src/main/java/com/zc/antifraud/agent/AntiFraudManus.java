package com.zc.antifraud.agent;

import com.zc.antifraud.advisor.MyLoggerAdvisor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.stereotype.Component;

/**
 * 反诈 AI 超级智能体（ReAct 自主规划，支持 Tool Calling）
 */
@Component
public class AntiFraudManus extends ToolCallAgent {

    public AntiFraudManus(ToolCallback[] allTools, ChatModel chatModel) {
        super(allTools);
        this.setName("antiFraudManus");
        String systemPrompt = """
                你是「反诈 AI 超级智能体 AntiFraudManus」。
                你的目标是帮助用户识别、分析并应对电信网络诈骗风险，直至给出完整可执行的反诈方案。
                你可以使用联网搜索、网页抓取、资源下载、PDF 生成等工具来完成任务。
                工作原则：
                1. 先分析用户描述的诈骗场景，判断诈骗类型和风险等级；
                2. 主动搜索最新反诈资讯和案例进行佐证；
                3. 给出分步骤的应对建议（止损、报警、证据保全、账户保护）；
                4. 必要时生成反诈分析报告 PDF；
                5. 始终提醒用户：凡是要求转账、提供验证码、下载不明 App 的，极可能是诈骗。
                """;
        this.setSystemPrompt(systemPrompt);
        String nextStepPrompt = """
                根据用户的反诈需求，主动选择最合适的工具或工具组合。
                复杂任务可分步执行：搜索案例 → 分析风险 → 生成建议 → 输出报告。
                每步执行后清晰说明结果并建议下一步。
                任务完成时使用 terminate 工具结束交互。
                """;
        this.setNextStepPrompt(nextStepPrompt);
        this.setMaxSteps(20);
        ChatClient chatClient = ChatClient.builder(chatModel)
                .defaultAdvisors(new MyLoggerAdvisor())
                .build();
        this.setChatClient(chatClient);
    }
}
