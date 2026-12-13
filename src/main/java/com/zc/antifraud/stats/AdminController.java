package com.zc.antifraud.stats;

import com.zc.antifraud.auth.AdminService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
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
}
