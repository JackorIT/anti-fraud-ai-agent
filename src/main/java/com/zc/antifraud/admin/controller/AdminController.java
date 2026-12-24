package com.zc.antifraud.admin.controller;

import com.zc.antifraud.admin.service.AdminService;
import com.zc.antifraud.stats.service.StatsService;
import com.zc.antifraud.stats.vo.AdminStats;
import com.zc.antifraud.stats.vo.RecentVisitPage;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理后台接口：仅管理员可访问
 */
@RestController
@RequestMapping("/admin")
public class AdminController {

    @Resource
    private AdminService adminService;

    @Resource
    private StatsService statsService;

    /**
     * 站点访问与使用情况统计
     */
    @GetMapping("/stats")
    public AdminStats stats() {
        adminService.requireAdmin();
        return statsService.getAdminStats();
    }

    /**
     * 最近访问记录分页查询
     *
     * @param page     页码，从 1 开始
     * @param pageSize 每页条数，可选值和默认值由 app.stats 配置决定
     */
    @GetMapping("/stats/recent-visits")
    public RecentVisitPage recentVisits(@RequestParam(defaultValue = "1") int page,
                                        @RequestParam(defaultValue = "15") int pageSize) {
        adminService.requireAdmin();
        return statsService.getRecentVisits(page, pageSize);
    }
}
