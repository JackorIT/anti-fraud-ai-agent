package com.zc.antifraud.auth;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/**
 * 当前请求的登录用户上下文
 * <p>
 * 由 {@link AuthInterceptor} 在请求进入业务代码前设置、请求结束后清理。
 */
public final class AuthContext {

    private static final ThreadLocal<Long> USER_ID = new ThreadLocal<>();

    private AuthContext() {
    }

    public static void setUserId(Long userId) {
        if (userId == null) {
            USER_ID.remove();
        } else {
            USER_ID.set(userId);
        }
    }

    /**
     * @return 当前登录用户 ID，未登录时为 null
     */
    public static Long getUserId() {
        return USER_ID.get();
    }

    /**
     * @return 当前登录用户 ID，未登录时抛出 401
     */
    public static long requireUserId() {
        Long userId = USER_ID.get();
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "请先登录");
        }
        return userId;
    }
}
