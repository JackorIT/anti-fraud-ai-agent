package com.zc.antifraud.auth;

/**
 * 注册 / 登录请求参数
 *
 * @param username  用户名
 * @param password  密码
 * @param nickname  昵称（仅注册时使用，可为空，默认使用用户名）
 */
public record LoginRequest(String username, String password, String nickname) {
}
