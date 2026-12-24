package com.zc.antifraud.stats.vo;

import java.util.List;

/**
 * 最近访问记录分页结果
 *
 * @param records  当前页访问记录
 * @param total    访问记录总数
 * @param page     当前页码（从 1 开始）
 * @param pageSize 每页条数
 */
public record RecentVisitPage(List<VisitRecord> records, long total, int page, int pageSize) {
}
