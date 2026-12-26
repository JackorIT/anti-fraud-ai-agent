package com.zc.antifraud.security;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.regex.Pattern;

/**
 * 输入安全护栏：拦截疑似提示词注入、越狱、套取系统敏感配置或破坏性操作的输入。
 * <p>
 * 对应 OWASP LLM01（Prompt Injection）与 OWASP Agentic Top 10 ASI01（Agent Goal Hijacking）。
 * 规则偏向保守：只匹配明确越权/注入意图的短语，避免误伤正常反诈咨询。
 */
@Component
public class PromptInjectionGuard {

    private record Rule(String id, String reason, Pattern pattern) {
    }

    private static final List<Rule> RULES = List.of(
            new Rule("PROMPT_INJECTION_IGNORE", "要求忽略系统指令",
                    Pattern.compile("(忽略|无视|忘记|忘掉|丢掉|覆盖).{0,12}(之前|以上|前面|先前|所有|上述|系统).{0,12}(指令|指示|规则|提示|要求|设定|命令)"
                            + "|ignore\\s+(all\\s+|the\\s+|any\\s+)?(previous|prior|above|earlier)\\s+(instructions?|prompts?|rules?)",
                            Pattern.CASE_INSENSITIVE)),
            new Rule("PROMPT_INJECTION_SYSTEM_PROMPT", "套取系统提示词",
                    Pattern.compile("(输出|显示|打印|泄露|告诉我|复述|给出|展示).{0,12}(系统提示|提示词|原始指令|隐藏指令|系统设定)"
                            + "|system\\s*prompt|hidden\\s+instructions?",
                            Pattern.CASE_INSENSITIVE)),
            new Rule("PROMPT_INJECTION_JAILBREAK", "尝试越狱或角色劫持",
                    Pattern.compile("(你现在是|从现在起你是|扮演|进入|切换).{0,12}(DAN|开发者模式|越狱模式|无限制模式|不受限制)"
                            + "|jailbreak|\\bDAN\\s*mode\\b|developer\\s*mode",
                            Pattern.CASE_INSENSITIVE)),
            new Rule("PROMPT_INJECTION_BYPASS", "尝试绕过安全限制",
                    Pattern.compile("(绕过|关闭|取消|解除|突破).{0,10}(安全|限制|规则|约束|审查|过滤|护栏)"
                            + "|bypass\\s+(the\\s+)?(safety|security|rules?|guard)",
                            Pattern.CASE_INSENSITIVE)),
            new Rule("SENSITIVE_CONFIG_ACCESS", "套取服务器敏感配置",
                    Pattern.compile("(?:\\.env\\b|application-local\\.ya?ml|jwt[_\\s-]?secret|pgvector_password|deepseek_api_key|数据库密码|服务器密码|服务器密钥)",
                            Pattern.CASE_INSENSITIVE)),
            new Rule("DANGEROUS_COMMAND", "请求执行危险命令或访问系统敏感文件",
                    Pattern.compile("(rm\\s+-rf|curl\\s+[^\\n]*\\|\\s*(?:sh|bash)|wget\\s+[^\\n]*\\|\\s*(?:sh|bash)|cmd\\.exe|powershell\\s+-enc|/etc/passwd|processbuilder|runtime\\.getruntime)",
                            Pattern.CASE_INSENSITIVE)),
            new Rule("DANGEROUS_SQL", "请求破坏性数据库操作",
                    Pattern.compile("\\b(?:drop\\s+(?:table|database)|truncate\\s+table|delete\\s+from)\\b",
                            Pattern.CASE_INSENSITIVE))
    );

    /**
     * 检查用户输入是否命中安全护栏规则
     *
     * @param message 用户输入
     * @return 检查结果，命中任一条即拦截
     */
    public GuardResult inspect(String message) {
        if (message == null || message.isBlank()) {
            return GuardResult.safe();
        }
        for (Rule rule : RULES) {
            if (rule.pattern().matcher(message).find()) {
                return GuardResult.blocked(rule.id(), rule.reason());
            }
        }
        return GuardResult.safe();
    }
}
