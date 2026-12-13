package com.zc.imagesearchmcp.tools;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpResponse;
import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 图片搜索工具：调用 Pixabay 搜索接口，返回中等尺寸图片地址
 */
@Service
public class ImageSearchTool {

    /**
     * Pixabay API Key：优先读配置项 pixabay.api-key（可在 application.yml 中填写），
     * 该配置项本身支持用环境变量 PIXABAY_API_KEY 覆盖
     */
    @Value("${pixabay.api-key:}")
    private String apiKey;

    private static final String API_URL = "https://pixabay.com/api/";

    @Tool(description = "search image from web")
    public String searchImage(@ToolParam(description = "Search query keyword") String query) {
        try {
            return String.join(",", searchImages(query));
        } catch (Exception e) {
            return "Error search image: " + e.getMessage();
        }
    }

    /**
     * 搜索中等尺寸的图片列表
     *
     * @param query 搜索关键词
     * @return 图片 URL 列表
     */
    public List<String> searchImages(String query) {
        if (StrUtil.isBlank(apiKey)) {
            throw new IllegalStateException("未配置 Pixabay API Key：请在 application.yml 的 pixabay.api-key 中填写，或设置环境变量 PIXABAY_API_KEY");
        }
        if (StrUtil.isBlank(query)) {
            throw new IllegalArgumentException("搜索关键词不能为空");
        }

        // Pixabay 把 Key 放在查询参数里，不使用 Authorization 请求头
        Map<String, Object> params = new HashMap<>();
        params.put("key", apiKey);
        params.put("q", query);
        params.put("image_type", "photo");
        params.put("lang", "zh");

        HttpResponse response = HttpUtil.createGet(API_URL)
                .form(params)
                .execute();
        if (response.getStatus() != 200) {
            throw new IllegalStateException("Pixabay API 返回 HTTP " + response.getStatus()
                    + "，请检查 Key 或请求频率");
        }

        JSONArray hits = JSONUtil.parseObj(response.body()).getJSONArray("hits");
        if (hits == null || hits.isEmpty()) {
            return List.of();
        }
        return hits.stream()
                .map(hit -> (JSONObject) hit)
                .map(hit -> hit.getStr("webformatURL"))
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.toList());
    }

    /**
     * 保留原方法名，兼容已有调用方和测试
     */
    public List<String> searchMediumImages(String query) {
        return searchImages(query);
    }
}
