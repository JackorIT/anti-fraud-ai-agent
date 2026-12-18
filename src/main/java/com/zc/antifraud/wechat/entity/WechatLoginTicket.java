package com.zc.antifraud.wechat.entity;

import lombok.Data;

import java.time.Instant;

/**
 * 微信扫码登录票据表 wechat_login_ticket
 */
@Data
public class WechatLoginTicket {

    private String ticket;

    private String status;

    private Long userId;

    private Instant expiresAt;

    private Instant createdAt;
}
