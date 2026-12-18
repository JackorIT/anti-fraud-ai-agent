package com.zc.antifraud.auth;

import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.BCrypt;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 短信验证码服务
 * <p>
 * 验证码只以 BCrypt 哈希入库，5 分钟有效。默认实现把验证码写入服务器日志；
 * 生产环境应接入真实短信网关（替换 log 部分），开发模式可通过配置把验证码直接返回给前端方便测试。
 */
@Service
@Slf4j
public class SmsService {

    private static final Pattern PHONE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");

    private static final Pattern CODE_PATTERN = Pattern.compile("^\\d{6}$");

    private static final long RESEND_INTERVAL_SECONDS = 60;

    private static final int MAX_VERIFY_ATTEMPTS = 5;

    private final JdbcTemplate jdbcTemplate;

    private final boolean devMode;

    private final long ttlMinutes;

    public SmsService(JdbcTemplate jdbcTemplate,
                      @Value("${app.sms.dev-mode:false}") boolean devMode,
                      @Value("${app.sms.code-ttl-minutes:5}") long ttlMinutes) {
        this.jdbcTemplate = jdbcTemplate;
        this.devMode = devMode;
        this.ttlMinutes = ttlMinutes;
    }

    /**
     * 生成并发送验证码
     *
     * @return 开发模式下返回明文验证码，生产环境返回 null
     */
    public SmsSendResult sendCode(String rawPhone) {
        String phone = validatePhone(rawPhone);
        List<Timestamp> lastSent = jdbcTemplate.query(
                "SELECT sent_at FROM sms_code WHERE phone = ?", (rs, rowNum) -> rs.getTimestamp(1), phone);
        if (!lastSent.isEmpty() && lastSent.get(0) != null) {
            long elapsed = Duration.between(lastSent.get(0).toInstant(), Instant.now()).getSeconds();
            if (elapsed < RESEND_INTERVAL_SECONDS) {
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                        "请 " + (RESEND_INTERVAL_SECONDS - elapsed) + " 秒后再获取验证码");
            }
        }

        String code = RandomUtil.randomNumbers(6);
        jdbcTemplate.update("""
                INSERT INTO sms_code (phone, code_hash, expires_at, attempts, sent_at)
                VALUES (?, ?, ?, 0, now())
                ON CONFLICT (phone) DO UPDATE SET
                    code_hash = EXCLUDED.code_hash,
                    expires_at = EXCLUDED.expires_at,
                    attempts = 0,
                    sent_at = now()
                """, phone, BCrypt.hashpw(code), Timestamp.from(Instant.now().plusSeconds(ttlMinutes * 60)));

        // 生产环境应替换为真实短信网关调用
        log.info("短信验证码已发送 phone={} code={}", maskPhone(phone), code);
        return new SmsSendResult(devMode ? code : null);
    }

    /**
     * 校验验证码，成功后立即删除，避免重复使用
     */
    public void verifyCode(String rawPhone, String rawCode) {
        String phone = validatePhone(rawPhone);
        if (StrUtil.isBlank(rawCode) || !CODE_PATTERN.matcher(rawCode.trim()).matches()) {
            throw new IllegalArgumentException("验证码为 6 位数字");
        }
        List<CodeRecord> records = jdbcTemplate.query(
                "SELECT code_hash, expires_at, attempts FROM sms_code WHERE phone = ?",
                (rs, rowNum) -> new CodeRecord(rs.getString("code_hash"), rs.getTimestamp("expires_at").toInstant(),
                        rs.getInt("attempts")), phone);
        if (records.isEmpty()) {
            throw new IllegalArgumentException("请先获取验证码");
        }
        CodeRecord record = records.get(0);
        if (Instant.now().isAfter(record.expiresAt())) {
            throw new IllegalArgumentException("验证码已过期，请重新获取");
        }
        if (record.attempts() >= MAX_VERIFY_ATTEMPTS) {
            throw new IllegalArgumentException("验证码错误次数过多，请重新获取");
        }
        if (!BCrypt.checkpw(rawCode.trim(), record.codeHash())) {
            jdbcTemplate.update("UPDATE sms_code SET attempts = attempts + 1 WHERE phone = ?", phone);
            throw new IllegalArgumentException("验证码错误");
        }
        jdbcTemplate.update("DELETE FROM sms_code WHERE phone = ?", phone);
    }

    private String validatePhone(String rawPhone) {
        String phone = StrUtil.trim(rawPhone);
        if (StrUtil.isBlank(phone) || !PHONE_PATTERN.matcher(phone).matches()) {
            throw new IllegalArgumentException("请输入正确的 11 位手机号");
        }
        return phone;
    }

    private String maskPhone(String phone) {
        return phone.substring(0, 3) + "****" + phone.substring(7);
    }

    private record CodeRecord(String codeHash, Instant expiresAt, int attempts) {
    }
}
