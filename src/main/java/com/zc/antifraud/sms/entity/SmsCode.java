package com.zc.antifraud.sms.entity;

import lombok.Data;

import java.time.Instant;

/**
 * 短信验证码表 sms_code
 */
@Data
public class SmsCode {

    private String phone;

    private String codeHash;

    private Instant expiresAt;

    private Integer attempts;

    private Instant sentAt;
}
