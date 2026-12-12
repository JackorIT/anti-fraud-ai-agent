package com.zc.antifraud.auth;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.HmacAlgorithm;
import cn.hutool.jwt.JWT;
import cn.hutool.jwt.signers.HMacJWTSigner;
import cn.hutool.jwt.signers.JWTSigner;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.concurrent.TimeUnit;

/**
 * 登录令牌（JWT）的签发与校验
 * <p>
 * 使用 HS256 签名；签名密钥来自配置 app.auth.jwt-secret，生产环境通过环境变量 JWT_SECRET 注入。
 */
@Component
@Slf4j
public class JwtUtil {

    private final JWTSigner signer;

    private final long tokenMillis;

    public JwtUtil(@Value("${app.auth.jwt-secret:123}") String secret,
                   @Value("${app.auth.token-days:30}") long tokenDays) {
        this.signer = new HMacJWTSigner(HmacAlgorithm.HmacSHA256.getValue(), secret.getBytes(StandardCharsets.UTF_8));
        this.tokenMillis = TimeUnit.DAYS.toMillis(tokenDays);
    }

    /**
     * 为指定用户签发登录令牌
     */
    public String createToken(long userId) {
        long now = System.currentTimeMillis();
        return JWT.create()
                .setPayload("uid", userId)
                .setIssuedAt(new Date(now))
                .setExpiresAt(new Date(now + tokenMillis))
                .setSigner(signer)
                .sign();
    }

    /**
     * 校验令牌的签名与有效期
     *
     * @param token 登录令牌
     * @return 令牌对应的用户 ID；令牌无效或已过期时返回 null
     */
    public Long parseUserId(String token) {
        if (StrUtil.isBlank(token)) {
            return null;
        }
        try {
            JWT jwt = JWT.of(token).setSigner(signer);
            if (!jwt.verify()) {
                return null;
            }
            Object exp = jwt.getPayload("exp");
            if (!(exp instanceof Number)) {
                return null;
            }
            // exp 按标准应为秒级时间戳；数值过大时按毫秒兼容处理
            long expiresAt = ((Number) exp).longValue();
            if (expiresAt > 1_000_000_000_000L) {
                expiresAt /= 1000;
            }
            if (expiresAt <= System.currentTimeMillis() / 1000) {
                return null;
            }
            Object uid = jwt.getPayload("uid");
            return uid instanceof Number ? ((Number) uid).longValue() : null;
        } catch (Exception e) {
            return null;
        }
    }
}
