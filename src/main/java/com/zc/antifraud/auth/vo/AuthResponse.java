package com.zc.antifraud.auth.vo;

/**
 * 注册 / 登录成功后的返回结果
 */
public record AuthResponse(String token, UserInfo user) {
}
