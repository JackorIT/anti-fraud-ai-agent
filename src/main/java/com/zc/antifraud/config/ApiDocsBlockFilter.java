package com.zc.antifraud.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * 接口文档访问拦截
 * <p>
 * 关闭 springdoc 后，/v3/api-docs 和 swagger-ui 不再可用，但 Knife4j 的静态页面 /doc.html
 * 以及 /webjars 下的静态资源仍然可以访问。生产环境通过本过滤器统一返回 404。
 * 开关：app.api-docs-block-enabled（生产环境为 true，本地开发默认关闭）。
 */
@Component
public class ApiDocsBlockFilter extends OncePerRequestFilter {

    private static final List<String> BLOCKED_PREFIXES = List.of(
            "/doc.html",
            "/swagger-ui",
            "/v3/api-docs",
            "/webjars/"
    );

    @Value("${app.api-docs-block-enabled:false}")
    private boolean enabled;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        // servletPath 是去掉 context-path（/api）之后的路径
        String path = request.getServletPath();
        if (enabled && path != null && BLOCKED_PREFIXES.stream().anyMatch(path::startsWith)) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        filterChain.doFilter(request, response);
    }
}
