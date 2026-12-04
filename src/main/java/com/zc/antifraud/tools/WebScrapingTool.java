package com.zc.antifraud.tools;

import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.net.URI;

/**
 * 网页抓取工具
 */
public class WebScrapingTool {

    // 请求超时时间（毫秒）
    private static final int TIMEOUT_MS = 15000;

    // 最多读取的页面大小（字节），避免超大页面占用过多内存
    private static final int MAX_BODY_BYTES = 2 * 1024 * 1024;

    // 最多跟随的重定向次数
    private static final int MAX_REDIRECTS = 5;

    @Tool(description = "Scrape the content of a web page")
    public String scrapeWebPage(@ToolParam(description = "URL of the web page to scrape") String url) {
        try {
            // 不让 Jsoup 自动跟随重定向，改为逐跳校验地址，防止通过重定向访问到内部地址
            String current = url;
            for (int i = 0; i < MAX_REDIRECTS; i++) {
                String error = SafeUrlChecker.check(current);
                if (error != null) {
                    return "Error scraping web page: " + error;
                }
                Connection.Response response = Jsoup.connect(current)
                        .followRedirects(false)
                        .timeout(TIMEOUT_MS)
                        .maxBodySize(MAX_BODY_BYTES)
                        .execute();
                int status = response.statusCode();
                if (status >= 300 && status < 400) {
                    String location = response.header("Location");
                    if (location == null || location.isBlank()) {
                        return "Error scraping web page: 重定向地址缺失";
                    }
                    current = URI.create(current).resolve(location).toString();
                    continue;
                }
                if (status >= 400) {
                    return "Error scraping web page: HTTP " + status;
                }
                return response.parse().html();
            }
            return "Error scraping web page: 重定向次数过多";
        } catch (Exception e) {
            return "Error scraping web page: " + e.getMessage();
        }
    }
}
