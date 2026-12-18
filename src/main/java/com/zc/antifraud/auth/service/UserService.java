package com.zc.antifraud.auth.service;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.BCrypt;
import com.zc.antifraud.auth.vo.UserInfo;
import com.zc.antifraud.auth.entity.AppUser;
import com.zc.antifraud.auth.mapper.UserMapper;
import jakarta.annotation.Resource;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;
import java.util.regex.Pattern;

/**
 * 用户服务：注册、登录、查询用户信息
 */
@Service
public class UserService {

    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z0-9_.@-]{4,32}$");

    private static final Pattern PHONE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");

    private static final int PASSWORD_MIN_LENGTH = 8;

    private static final int PASSWORD_MAX_LENGTH = 14;

    private static final int NICKNAME_MAX_LENGTH = 20;

    // 系统内置管理员用户名（由 schema.sql 插入）
    private static final String ADMIN_USERNAME = "admin";

    // 用户不存在时用它做一次校验，避免通过响应时间判断用户名是否存在
    private static final String DUMMY_PASSWORD_HASH = BCrypt.hashpw("dummy-password-for-timing");

    @Resource
    private UserMapper userMapper;

    /**
     * 注册新用户
     *
     * @throws ResponseStatusException 用户名/手机号已被注册（409）或参数不合法（400）
     */
    public UserInfo register(String username, String password, String nickname, String phone) {
        String normalizedUsername = validateUsername(username);
        validatePassword(password, normalizedUsername);
        String normalizedPhone = validatePhone(phone);
        // 管理员账号由系统内置，不允许通过公开注册接口创建
        if (isAdminUsername(normalizedUsername)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "管理员账号由系统内置，不可注册");
        }
        Long phoneCount = userMapper.countByPhone(normalizedPhone);
        if (phoneCount != null && phoneCount > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "该手机号已被注册");
        }
        String normalizedNickname = StrUtil.blankToDefault(StrUtil.trim(nickname), normalizedUsername);
        if (normalizedNickname.length() > NICKNAME_MAX_LENGTH) {
            throw new IllegalArgumentException("昵称不能超过 " + NICKNAME_MAX_LENGTH + " 个字符");
        }
        AppUser user = new AppUser();
        user.setUsername(normalizedUsername);
        user.setPasswordHash(BCrypt.hashpw(password));
        user.setNickname(normalizedNickname);
        user.setPhone(normalizedPhone);
        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "该用户名已被注册");
        }
        return new UserInfo(user.getId(), normalizedUsername, normalizedNickname,
                isAdminUsername(normalizedUsername));
    }

    /**
     * 校验用户名与密码
     *
     * @return 用户信息；用户名或密码不正确时返回 null
     */
    public UserInfo login(String username, String password) {
        AppUser user = userMapper.selectByUsername(StrUtil.trim(username));
        String rawPassword = StrUtil.nullToEmpty(password);
        if (user == null) {
            BCrypt.checkpw(rawPassword, DUMMY_PASSWORD_HASH);
            return null;
        }
        if (!BCrypt.checkpw(rawPassword, user.getPasswordHash())) {
            return null;
        }
        return toUserInfo(user);
    }

    public UserInfo findById(long id) {
        return toUserInfo(userMapper.selectById(id));
    }

    /**
     * 按手机号查询用户（用于短信验证码登录）
     */
    public UserInfo findByPhone(String phone) {
        return toUserInfo(userMapper.selectByPhone(phone));
    }

    /**
     * 按微信 openid 查找用户；首次微信登录时自动创建账号
     */
    public UserInfo findOrCreateWechatUser(String openid, String defaultNickname) {
        if (StrUtil.isBlank(openid)) {
            throw new IllegalArgumentException("微信 openid 不能为空");
        }
        AppUser existing = userMapper.selectByWechatOpenid(openid);
        if (existing != null) {
            return toUserInfo(existing);
        }
        String username = "wx_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        String nickname = StrUtil.blankToDefault(StrUtil.trim(defaultNickname), "微信用户");
        AppUser user = new AppUser();
        user.setUsername(username);
        user.setPasswordHash(BCrypt.hashpw(UUID.randomUUID().toString()));
        user.setNickname(nickname);
        user.setWechatOpenid(openid);
        try {
            userMapper.insert(user);
            return new UserInfo(user.getId(), username, nickname, false);
        } catch (DuplicateKeyException e) {
            AppUser retry = userMapper.selectByWechatOpenid(openid);
            if (retry == null) {
                throw e;
            }
            return toUserInfo(retry);
        }
    }

    private UserInfo toUserInfo(AppUser user) {
        if (user == null) {
            return null;
        }
        return new UserInfo(user.getId(), user.getUsername(), user.getNickname(),
                isAdminUsername(user.getUsername()));
    }

    private boolean isAdminUsername(String username) {
        return ADMIN_USERNAME.equalsIgnoreCase(StrUtil.trim(username));
    }

    private String validateUsername(String username) {
        String normalized = StrUtil.trim(username);
        if (StrUtil.isBlank(normalized) || !USERNAME_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException("用户名需为 4~32 位，只能包含字母、数字、_ . @ -");
        }
        return normalized;
    }

    private String validatePhone(String phone) {
        String normalized = StrUtil.trim(phone);
        if (StrUtil.isBlank(normalized) || !PHONE_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException("请输入正确的 11 位手机号");
        }
        return normalized;
    }

    private void validatePassword(String password, String username) {
        if (StrUtil.isBlank(password) || password.length() < PASSWORD_MIN_LENGTH || password.length() > PASSWORD_MAX_LENGTH) {
            throw new IllegalArgumentException("密码长度需为 " + PASSWORD_MIN_LENGTH + "~" + PASSWORD_MAX_LENGTH + " 位");
        }
        boolean hasLetter = password.matches(".*[A-Za-z].*");
        boolean hasDigit = password.matches(".*\\d.*");
        boolean hasSymbol = password.matches(".*[^A-Za-z0-9].*");
        int kinds = (hasLetter ? 1 : 0) + (hasDigit ? 1 : 0) + (hasSymbol ? 1 : 0);
        if (kinds < 2) {
            throw new IllegalArgumentException("密码需包含字母、数字、标点符号中的至少 2 种");
        }
        if (password.matches(".*\\s.*") || password.matches(".*[\\u4e00-\\u9fa5].*")) {
            throw new IllegalArgumentException("密码不允许包含空格或中文");
        }
        if (StrUtil.isNotBlank(username) && password.toLowerCase().contains(username.toLowerCase())) {
            throw new IllegalArgumentException("密码不可包含完整用户名");
        }
    }
}
