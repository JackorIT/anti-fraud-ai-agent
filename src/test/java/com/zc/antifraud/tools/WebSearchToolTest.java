package com.zc.antifraud.tools;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class WebSearchToolTest {

    @Value("${spring.ai.deepseek.api-key}")
    private String deepSeekApiKey;

    @Value("${search-api.search-url}")
    private String searchApiUrl;

    @Test
    void searchWeb() {
        WebSearchTool webSearchTool = new WebSearchTool(deepSeekApiKey, searchApiUrl);
        String query = "国家反诈中心 最新电信网络诈骗手法";
        String result = webSearchTool.searchWeb(query);
        Assertions.assertNotNull(result);
    }
}
