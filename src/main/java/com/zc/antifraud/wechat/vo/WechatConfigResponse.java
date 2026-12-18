package com.zc.antifraud.wechat.vo;

/**
 * 前端是否需要展示微信登录入口
 */
public record WechatConfigResponse(boolean enabled, boolean mockMode) {
}
