package com.zc.antifraud.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * AI 接口限流拦截器
 * <p>
 * 项目部署到公网后接口没有登录鉴权，通过限流控制被恶意刷量的风险：
 * 1. 单个 IP 每分钟最多访问次数；2. 全站每日访问总次数上限。
 * 两个上限都可通过配置调整（app.ratelimit.*）。
 */
@Component
@Slf4j
public class ApiRateLimitInterceptor implements HandlerInterceptor {

    private static final long MINUTE_MILLIS = 60_000L;

    @Value("${app.ratelimit.per-minute:10}")
    private int perMinute;

    @Value("${app.ratelimit.daily:300}")
    private long daily;

    // 每个 IP 最近一次分钟窗口内的访问时间
    private final Map<String, Deque<Long>> recentByIp = new ConcurrentHashMap<>();

    // 全站当日访问计数
    private final AtomicLong dayCount = new AtomicLong();
    private volatile String currentDay = "";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 跨域预检请求不占用额度
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        long now = System.currentTimeMillis();
        String ip = resolveClientIp(request);
        Deque<Long> recent = recentByIp.computeIfAbsent(ip, key -> new ArrayDeque<>());
        synchronized (recent) {
            while (!recent.isEmpty() && now - recent.peekFirst() > MINUTE_MILLIS) {
                recent.removeFirst();
            }
            if (recent.size() >= perMinute) {
                reject(response, "请求过于频繁，请稍后再试");
                return false;
            }
            recent.addLast(now);
        }
        // 日期变化时重置全站计数
        String today = LocalDate.now().toString();
        if (!today.equals(currentDay)) {
            synchronized (this) {
                if (!today.equals(currentDay)) {
                    currentDay = today;
                    dayCount.set(0);
                }
            }
        }
        if (dayCount.incrementAndGet() > daily) {
            reject(response, "今日体验次数已用完，请明天再来");
            return false;
        }
        return true;
    }

    /**
     * 解析客户端真实 IP：后端部署在 Nginx 之后，优先读取代理传递的请求头
     */
    private String resolveClientIp(HttpServletRequest request) {
        String remoteAddr = request.getRemoteAddr();
        // 只有请求来自内网（即 Nginx 容器）时才信任转发头，避免客户端伪造
        boolean fromProxy = remoteAddr != null && (remoteAddr.startsWith("10.")
                || remoteAddr.startsWith("192.168.") || isDockerInternal(remoteAddr) || "127.0.0.1".equals(remoteAddr) || "0:0:0:0:0:0:0:1".equals(remoteAddr));
        if (fromProxy) {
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

    private boolean isDockerInternal(String addr) {
        if (!addr.startsWith("172.")) {
            return false;
        }
        int second = Integer.parseInt(addr.split("\\.")[1]);
        return second >= 16 && second <= 31;
    }

    private void reject(HttpServletResponse response, String message) throws IOException {
        response.setStatus(429);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":429,\"message\":\"" + message + "\"}");
    }
}
