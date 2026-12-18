package com.zc.antifraud.stats.controller;

import com.zc.antifraud.auth.AuthContext;
import com.zc.antifraud.stats.service.StatsService;
import com.zc.antifraud.stats.vo.PageViewRequest;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 页面浏览上报接口：匿名可访问，已登录时会顺带关联用户 ID
 */
@RestController
@RequestMapping("/stats")
public class StatsController {

    @Resource
    private StatsService statsService;

    /**
     * 前端在路由切换后调用，记录一次页面浏览
     */
    @PostMapping("/page-view")
    public boolean pageView(@RequestBody(required = false) PageViewRequest request, HttpServletRequest httpRequest) {
        String path = request == null ? "/" : request.path();
        statsService.recordVisit(
                path,
                resolveClientIp(httpRequest),
                httpRequest.getHeader("User-Agent"),
                AuthContext.getUserId());
        return true;
    }

    /**
     * 只有请求来自 Nginx 等内网代理时才信任转发头，避免客户端伪造 IP
     */
    private String resolveClientIp(HttpServletRequest request) {
        String remoteAddr = request.getRemoteAddr();
        if (remoteAddr != null && isTrustedProxy(remoteAddr)) {
            String realIp = request.getHeader("X-Real-IP");
            if (realIp != null && !realIp.isBlank()) {
                return realIp.trim();
            }
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                return forwarded.split(",")[0].trim();
            }
        }
        return remoteAddr == null ? "unknown" : remoteAddr;
    }

    private boolean isTrustedProxy(String address) {
        return address.startsWith("10.")
                || address.startsWith("192.168.")
                || address.startsWith("127.")
                || "0:0:0:0:0:0:0:1".equals(address)
                || (address.startsWith("172.") && isDockerNetwork(address));
    }

    private boolean isDockerNetwork(String address) {
        try {
            String[] parts = address.split("\\.");
            if (parts.length < 2) {
                return false;
            }
            int second = Integer.parseInt(parts[1]);
            return second >= 16 && second <= 31;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
