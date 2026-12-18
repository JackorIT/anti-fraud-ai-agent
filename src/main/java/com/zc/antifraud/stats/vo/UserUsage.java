package com.zc.antifraud.stats.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * 单个用户的使用情况
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserUsage {

    private Long userId;

    private String username;

    private String nickname;

    private long visits;

    private long conversations;

    private long messages;

    private Instant lastVisitAt;

    private Instant lastMessageAt;
}
