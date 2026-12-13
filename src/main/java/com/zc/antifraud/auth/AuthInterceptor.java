package com.zc.antifraud.auth;

import cn.hutool.core.util.StrUtil;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * 登录鉴权拦截器
 * <p>
 * 受保护的接口必须携带请求头 Authorization: Bearer &lt;token&gt;，校验通过后把当前用户 ID 放入 {@link AuthContext}。
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    private static final String BEARER_PREFIX = "Bearer ";

    // 页面浏览上报允许匿名访问；如果请求带了有效令牌，则顺带识别当前用户
    private static final String OPTIONAL_AUTH_PATH = "/stats/page-view";

    @Resource
    private JwtUtil jwtUtil;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws IOException {
        // 跨域预检请求不携带 Authorization 头，直接放行，否则浏览器会拿到 401 并报 Failed to fetch
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        if (OPTIONAL_AUTH_PATH.equals(request.getServletPath())) {
            AuthContext.setUserId(jwtUtil.parseUserId(extractToken(request)));
            return true;
        }
        Long userId = jwtUtil.parseUserId(extractToken(request));
        if (userId == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write("{\"code\":401,\"message\":\"请先登录\"}");
            return false;
        }
        AuthContext.setUserId(userId);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        AuthContext.setUserId(null);
    }

    private String extractToken(HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        if (StrUtil.isBlank(authorization)) {
            return null;
        }
        if (authorization.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
            return authorization.substring(BEARER_PREFIX.length()).trim();
        }
        return authorization.trim();
    }
}
