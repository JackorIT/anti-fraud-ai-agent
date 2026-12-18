package com.zc.antifraud.admin.service;

import com.zc.antifraud.auth.AuthContext;
import com.zc.antifraud.auth.service.UserService;
import com.zc.antifraud.auth.vo.UserInfo;
import jakarta.annotation.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * 管理员权限校验：只有系统内置的 admin 账号可以查看后台统计
 */
@Service
public class AdminService {

    @Resource
    private UserService userService;

    /**
     * @return 当前登录的管理员信息；不是管理员时抛出 403
     */
    public UserInfo requireAdmin() {
        UserInfo user = userService.findById(AuthContext.requireUserId());
        if (user == null || !user.admin()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "仅管理员可访问");
        }
        return user;
    }
}
