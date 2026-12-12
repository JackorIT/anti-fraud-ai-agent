package com.zc.antifraud.auth;

import jakarta.annotation.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * 用户注册与登录接口
 */
@RestController
@RequestMapping("/auth")
public class AuthController {

    @Resource
    private UserService userService;

    @Resource
    private JwtUtil jwtUtil;

    /**
     * 用户注册，成功后自动登录
     */
    @PostMapping("/register")
    public AuthResponse register(@RequestBody LoginRequest request) {
        UserInfo user = userService.register(request.username(), request.password(), request.nickname());
        return new AuthResponse(jwtUtil.createToken(user.id()), user);
    }

    /**
     * 用户登录
     */
    @PostMapping("/login")
    public AuthResponse login(@RequestBody LoginRequest request) {
        UserInfo user = userService.login(request.username(), request.password());
        if (user == null) {
            throw new IllegalArgumentException("用户名或密码错误");
        }
        return new AuthResponse(jwtUtil.createToken(user.id()), user);
    }

    /**
     * 获取当前登录用户信息（用于页面刷新后恢复登录状态）
     */
    @GetMapping("/me")
    public UserInfo currentUser() {
        UserInfo user = userService.findById(AuthContext.requireUserId());
        if (user == null) {
            // 令牌有效但用户已被删除
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "用户不存在，请重新登录");
        }
        return user;
    }

    /**
     * 退出登录：登录状态保存在前端的令牌里，由前端清除即可
     */
    @PostMapping("/logout")
    public boolean logout() {
        return true;
    }
}
