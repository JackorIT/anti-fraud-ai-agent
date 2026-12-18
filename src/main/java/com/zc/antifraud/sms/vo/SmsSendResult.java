package com.zc.antifraud.sms.vo;

/**
 * 验证码发送结果
 *
 * @param devCode 仅开发环境返回验证码方便测试；生产环境为 null，验证码必须通过真实短信渠道下发
 */
public record SmsSendResult(String devCode) {
}
