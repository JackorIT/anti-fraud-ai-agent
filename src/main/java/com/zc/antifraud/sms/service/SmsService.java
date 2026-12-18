package com.zc.antifraud.sms.service;

import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.BCrypt;
import com.zc.antifraud.sms.vo.SmsSendResult;
import com.zc.antifraud.sms.entity.SmsCode;
import com.zc.antifraud.sms.mapper.SmsCodeMapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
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

    @Resource
    private SmsCodeMapper smsCodeMapper;

    private final boolean devMode;

    private final long ttlMinutes;

    public SmsService(@Value("${app.sms.dev-mode:false}") boolean devMode,
                      @Value("${app.sms.code-ttl-minutes:5}") long ttlMinutes) {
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
        SmsCode existing = smsCodeMapper.selectByPhone(phone);
        if (existing != null && existing.getSentAt() != null) {
            long elapsed = Duration.between(existing.getSentAt(), Instant.now()).getSeconds();
            if (elapsed < RESEND_INTERVAL_SECONDS) {
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                        "请 " + (RESEND_INTERVAL_SECONDS - elapsed) + " 秒后再获取验证码");
            }
        }

        String code = RandomUtil.randomNumbers(6);
        SmsCode record = new SmsCode();
        record.setPhone(phone);
        record.setCodeHash(BCrypt.hashpw(code));
        record.setExpiresAt(Instant.now().plusSeconds(ttlMinutes * 60));
        smsCodeMapper.upsert(record);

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
        SmsCode record = smsCodeMapper.selectByPhone(phone);
        if (record == null) {
            throw new IllegalArgumentException("请先获取验证码");
        }
        if (Instant.now().isAfter(record.getExpiresAt())) {
            throw new IllegalArgumentException("验证码已过期，请重新获取");
        }
        int attempts = record.getAttempts() == null ? 0 : record.getAttempts();
        if (attempts >= MAX_VERIFY_ATTEMPTS) {
            throw new IllegalArgumentException("验证码错误次数过多，请重新获取");
        }
        if (!BCrypt.checkpw(rawCode.trim(), record.getCodeHash())) {
            smsCodeMapper.incrementAttempts(phone);
            throw new IllegalArgumentException("验证码错误");
        }
        smsCodeMapper.deleteByPhone(phone);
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
}
