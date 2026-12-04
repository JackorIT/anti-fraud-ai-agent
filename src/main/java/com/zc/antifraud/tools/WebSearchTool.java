package com.zc.antifraud.tools;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * 网页搜索工具（基于 DeepSeek Search API，与 DeepSeek 对话接口共用同一个 API Key）
 */
public class WebSearchTool {

    // DeepSeek 搜索接口地址
    private static final String DEFAULT_SEARCH_API_URL = "https://api.deepseek.com/v1/tools/search";

    // 接口限制：查询词最多 128 个字符
    private static final int MAX_QUERY_LENGTH = 128;

    // 返回给模型的结果条数
    private static final int RESULT_COUNT = 5;

    private final String apiKey;

    private final String searchApiUrl;

    public WebSearchTool(String apiKey, String searchApiUrl) {
        this.apiKey = apiKey;
        this.searchApiUrl = StrUtil.blankToDefault(searchApiUrl, DEFAULT_SEARCH_API_URL);
    }

    @Tool(description = "Search for the latest information on the web")
    public String searchWeb(
            @ToolParam(description = "Search query keyword") String query) {
        Map<String, Object> paramMap = new HashMap<>();
        paramMap.put("query", StrUtil.sub(query, 0, MAX_QUERY_LENGTH));
        paramMap.put("count", RESULT_COUNT);
        try {
            String response = HttpRequest.post(searchApiUrl)
                    .header("Authorization", "Bearer " + apiKey)
                    .contentType("application/json")
                    .body(JSONUtil.toJsonStr(paramMap))
                    .timeout(30000)
                    .execute()
                    .body();
            JSONObject jsonObject = JSONUtil.parseObj(response);
            // 接口报错时返回 OpenAI 兼容格式的 error
            JSONObject error = jsonObject.getJSONObject("error");
            if (error != null) {
                return "Error searching the web: " + error.getStr("message");
            }
            // 取出返回结果的前 N 条
            JSONArray results = jsonObject.getJSONArray("results");
            if (results == null || results.isEmpty()) {
                return "No results found for query: " + query;
            }
            // 拼接搜索结果为字符串
            return IntStream.range(0, Math.min(RESULT_COUNT, results.size()))
                    .mapToObj(i -> {
                        JSONObject item = results.getJSONObject(i);
                        String summary = StrUtil.blankToDefault(item.getStr("summary"), item.getStr("snippet"));
                        return String.format("[%d] 标题：%s\n链接：%s\n来源：%s\n发布时间：%s\n摘要：%s",
                                i + 1,
                                item.getStr("title"),
                                item.getStr("url"),
                                item.getStr("site_name"),
                                item.getStr("date"),
                                summary);
                    })
                    .collect(Collectors.joining("\n\n"));
        } catch (Exception e) {
            return "Error searching the web: " + e.getMessage();
        }
    }
}
