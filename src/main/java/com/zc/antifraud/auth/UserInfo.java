package com.zc.antifraud.auth;

/**
 * 用户信息（不含密码）
 */
public record UserInfo(long id, String username, String nickname) {
}
