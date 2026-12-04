package com.zc.antifraud.config;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/**
 * 演示模式开关：配置 app.mock-mode=true 时才使用 MockChatModel，
 * 否则使用 application.yml 中配置的真实大模型（DeepSeek）。
 */
@Configuration
@ConditionalOnProperty(name = "app.mock-mode", havingValue = "true")
public class ChatModelConfig {

    @Bean
    @Primary
    public ChatModel chatModel() {
        return new MockChatModel();
    }
}