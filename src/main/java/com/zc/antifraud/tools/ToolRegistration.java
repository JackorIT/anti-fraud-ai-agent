package com.zc.antifraud.tools;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 集中的工具注册类
 */
@Slf4j
@Configuration
public class ToolRegistration {

    // 与 DeepSeek 对话接口共用同一个 API Key
    @Value("${spring.ai.deepseek.api-key}")
    private String deepSeekApiKey;

    @Value("${search-api.search-url:https://api.deepseek.com/v1/tools/search}")
    private String searchApiUrl;

    // 高风险工具开关：本地开发默认开启；生产环境通过 application-prod.yml 关闭
    // 文件读写：可能被诱导读取或覆盖服务器上的文件
    @Value("${app.tools.file-enabled:true}")
    private boolean fileToolEnabled;

    // 终端操作：会在服务器上执行命令
    @Value("${app.tools.terminal-enabled:true}")
    private boolean terminalToolEnabled;

    // 资源下载：会把外部文件写入服务器磁盘
    @Value("${app.tools.download-enabled:true}")
    private boolean downloadToolEnabled;

    @Bean
    public ToolCallback[] allTools() {
        List<Object> tools = new ArrayList<>();
        if (fileToolEnabled) {
            tools.add(new FileOperationTool());
        }
        tools.add(new WebSearchTool(deepSeekApiKey, searchApiUrl));
        tools.add(new WebScrapingTool());
        if (downloadToolEnabled) {
            tools.add(new ResourceDownloadTool());
        }
        if (terminalToolEnabled) {
            tools.add(new TerminalOperationTool());
        }
        tools.add(new PDFGenerationTool());
        tools.add(new TerminateTool());
        ToolCallback[] callbacks = ToolCallbacks.from(tools.toArray());
        // 启动时打印已注册的工具，便于核对不同环境下的工具裁剪结果
        log.info("智能体已注册 {} 个工具：{}", callbacks.length,
                Arrays.stream(callbacks).map(ToolCallback::getToolDefinition).map(ToolDefinition::name).toList());
        return callbacks;
    }
}
