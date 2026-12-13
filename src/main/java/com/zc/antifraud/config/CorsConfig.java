package com.zc.antifraud.config;

import com.zc.antifraud.auth.AuthInterceptor;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 全局跨域配置
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    @Resource
    private ApiRateLimitInterceptor apiRateLimitInterceptor;

    @Resource
    private AuthInterceptor authInterceptor;

    // 是否开启 AI 接口限流（生产环境在 application-prod.yml 中开启）
    @Value("${app.ratelimit.enabled:false}")
    private boolean rateLimitEnabled;

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        // 覆盖所有请求
        registry.addMapping("/**")
                // 允许发送 Cookie
                .allowCredentials(true)
                // 放行哪些域名（必须用 patterns，否则 * 会和 allowCredentials 冲突）
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .exposedHeaders("*");
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 登录鉴权先于限流执行：未登录的请求直接返回 401，不占用限流额度
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/ai/**", "/chat/**", "/admin/**", "/stats/**", "/auth/me", "/auth/logout");
        if (rateLimitEnabled) {
            // 只对 AI 接口限流（这些接口会消耗大模型额度）
            registry.addInterceptor(apiRateLimitInterceptor).addPathPatterns("/ai/**");
        }
    }
}
