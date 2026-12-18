package com.zc.antifraud.auth.vo;

/**
 * 用户信息（不含密码）
 *
 * @param admin 是否为管理员（内置 admin 账号）
 */
public record UserInfo(long id, String username, String nickname, boolean admin) {
}
