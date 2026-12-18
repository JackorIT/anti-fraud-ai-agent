package com.zc.antifraud.auth.vo;

/**
 * 注册 / 登录请求参数
 *
 * @param username  用户名（账号登录/注册）
 * @param password  密码（账号登录/注册）
 * @param nickname  昵称（仅注册时使用，可为空，默认使用用户名）
 * @param phone     手机号（手机号验证码登录/注册）
 * @param code      短信验证码（手机号验证码登录/注册）
 */
public record LoginRequest(String username, String password, String nickname, String phone, String code) {
}
