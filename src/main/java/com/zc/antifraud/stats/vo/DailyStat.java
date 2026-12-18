package com.zc.antifraud.stats.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * 每日访问与消息趋势
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DailyStat {

    private LocalDate date;

    private long visits;

    private long messages;
}
