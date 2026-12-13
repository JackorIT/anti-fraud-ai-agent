package com.zc.antifraud.stats;

import java.time.LocalDate;

/**
 * 每日访问与消息趋势
 */
public record DailyStat(LocalDate date, long visits, long messages) {
}
