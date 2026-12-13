package com.zc.antifraud.auth;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.BCrypt;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.regex.Pattern;

/**
 * 用户服务：注册、登录、查询用户信息
 */
@Service
public class UserService {

    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z0-9_.@-]{4,32}$");

    private static final int PASSWORD_MIN_LENGTH = 6;

    private static final int PASSWORD_MAX_LENGTH = 32;

    private static final int NICKNAME_MAX_LENGTH = 20;

    // 系统内置管理员用户名（由 schema.sql 插入，密码默认为 admin）
    private static final String ADMIN_USERNAME = "admin";

    // 用户不存在时用它做一次校验，避免通过响应时间判断用户名是否存在
    private static final String DUMMY_PASSWORD_HASH = BCrypt.hashpw("dummy-password-for-timing");

    private final JdbcTemplate jdbcTemplate;

    public UserService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * 注册新用户
     *
     * @throws ResponseStatusException 用户名已被注册（409）或参数不合法（400）
     */
    public UserInfo register(String username, String password, String nickname) {
        String normalizedUsername = validateUsername(username);
        validatePassword(password);
        // 管理员账号由系统内置，不允许通过公开注册接口创建
        if (isAdminUsername(normalizedUsername)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "管理员账号由系统内置，不可注册");
        }
        String normalizedNickname = StrUtil.blankToDefault(StrUtil.trim(nickname), normalizedUsername);
        if (normalizedNickname.length() > NICKNAME_MAX_LENGTH) {
            throw new IllegalArgumentException("昵称不能超过 " + NICKNAME_MAX_LENGTH + " 个字符");
        }
        try {
            jdbcTemplate.update(
                    "INSERT INTO app_user (username, password_hash, nickname) VALUES (?, ?, ?)",
                    normalizedUsername, BCrypt.hashpw(password), normalizedNickname);
        } catch (DuplicateKeyException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "该用户名已被注册");
        }
        return new UserInfo(findIdByUsername(normalizedUsername), normalizedUsername, normalizedNickname,
                isAdminUsername(normalizedUsername));
    }

    /**
     * 校验用户名与密码
     *
     * @return 用户信息；用户名或密码不正确时返回 null
     */
    public UserInfo login(String username, String password) {
        String normalizedUsername = StrUtil.trim(username);
        String rawPassword = StrUtil.nullToEmpty(password);
        List<String> passwordHashes = jdbcTemplate.query(
                "SELECT password_hash FROM app_user WHERE username = ?", (rs, rowNum) -> rs.getString(1), normalizedUsername);
        if (passwordHashes.isEmpty()) {
            BCrypt.checkpw(rawPassword, DUMMY_PASSWORD_HASH);
            return null;
        }
        if (!BCrypt.checkpw(rawPassword, passwordHashes.get(0))) {
            return null;
        }
        return findById(findIdByUsername(normalizedUsername));
    }

    public UserInfo findById(long id) {
        List<UserInfo> users = jdbcTemplate.query(
                "SELECT id, username, nickname FROM app_user WHERE id = ?",
                (rs, rowNum) -> new UserInfo(rs.getLong(1), rs.getString(2), rs.getString(3),
                        isAdminUsername(rs.getString(2))), id);
        return users.isEmpty() ? null : users.get(0);
    }

    private long findIdByUsername(String username) {
        Long id = jdbcTemplate.queryForObject("SELECT id FROM app_user WHERE username = ?", Long.class, username);
        if (id == null) {
            throw new IllegalStateException("用户不存在: " + username);
        }
        return id;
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

    private void validatePassword(String password) {
        if (StrUtil.isBlank(password) || password.length() < PASSWORD_MIN_LENGTH || password.length() > PASSWORD_MAX_LENGTH) {
            throw new IllegalArgumentException("密码长度需为 " + PASSWORD_MIN_LENGTH + "~" + PASSWORD_MAX_LENGTH + " 位");
        }
    }
}
