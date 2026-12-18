package com.zc.antifraud.auth.entity;

import lombok.Data;

import java.time.Instant;

/**
 * 用户表 app_user
 */
@Data
public class AppUser {

    private Long id;

    private String username;

    private String passwordHash;

    private String nickname;

    private String phone;

    private String wechatOpenid;

    private Instant createdAt;
}
