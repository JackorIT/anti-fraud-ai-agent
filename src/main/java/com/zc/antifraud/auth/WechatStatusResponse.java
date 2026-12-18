package com.zc.antifraud.auth;

/**
 * 微信扫码登录状态
 *
 * @param status PENDING（待扫码）/ CONFIRMED（已确认，token 和 user 有值）/ EXPIRED（票据过期）
 */
public record WechatStatusResponse(String status, String token, UserInfo user) {
}
