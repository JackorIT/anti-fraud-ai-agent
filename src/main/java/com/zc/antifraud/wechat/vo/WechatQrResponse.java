package com.zc.antifraud.wechat.vo;

/**
 * 微信扫码登录票据
 *
 * @param ticket   轮询状态用的票据
 * @param qrUrl    二维码内容：演示模式为本地模拟页，真实模式为微信开放平台授权地址
 * @param mockMode 是否为演示模式
 */
public record WechatQrResponse(String ticket, String qrUrl, boolean mockMode) {
}
