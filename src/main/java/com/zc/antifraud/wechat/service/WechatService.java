package com.zc.antifraud.wechat.service;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.zc.antifraud.auth.JwtUtil;
import com.zc.antifraud.auth.service.UserService;
import com.zc.antifraud.auth.vo.UserInfo;
import com.zc.antifraud.wechat.vo.WechatConfigResponse;
import com.zc.antifraud.wechat.vo.WechatQrResponse;
import com.zc.antifraud.wechat.vo.WechatStatusResponse;
import com.zc.antifraud.wechat.entity.WechatLoginTicket;
import com.zc.antifraud.wechat.mapper.WechatTicketMapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;

/**
 * 微信扫码登录
 * <p>
 * 真实模式：使用微信开放平台网站应用的扫码授权流程，code 换取 openid 后自动注册/登录。
 * 演示模式：不调用微信接口，前端用模拟确认按钮代替扫码，仅用于本地测试。
 */
@Service
@Slf4j
public class WechatService {

    private static final String MOCK_OPENID = "mock_wechat_user";

    @Resource
    private WechatTicketMapper wechatTicketMapper;

    @Resource
    private JwtUtil jwtUtil;

    @Resource
    private UserService userService;

    private final boolean enabled;

    private final boolean mockMode;

    private final String appid;

    private final String secret;

    private final String redirectUri;

    public WechatService(@Value("${app.wechat.enabled:false}") boolean enabled,
                         @Value("${app.wechat.mock-mode:false}") boolean mockMode,
                         @Value("${app.wechat.appid:}") String appid,
                         @Value("${app.wechat.secret:}") String secret,
                         @Value("${app.wechat.redirect-uri:}") String redirectUri) {
        this.enabled = enabled;
        this.mockMode = mockMode;
        this.appid = appid;
        this.secret = secret;
        this.redirectUri = redirectUri;
    }

    public WechatConfigResponse config() {
        return new WechatConfigResponse(enabled || mockMode, mockMode);
    }

    /**
     * 创建扫码登录票据，返回二维码内容
     */
    public WechatQrResponse createTicket() {
        if (!enabled && !mockMode) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "微信登录未启用");
        }
        String ticket = UUID.randomUUID().toString().replace("-", "");
        WechatLoginTicket record = new WechatLoginTicket();
        record.setTicket(ticket);
        record.setStatus("PENDING");
        record.setExpiresAt(Instant.now().plusSeconds(300));
        wechatTicketMapper.insert(record);
        String qrUrl = mockMode
                ? "/wechat-mock?ticket=" + ticket
                : buildAuthorizeUrl(ticket);
        return new WechatQrResponse(ticket, qrUrl, mockMode);
    }

    /**
     * 前端轮询扫码状态
     */
    public WechatStatusResponse status(String rawTicket) {
        String ticket = StrUtil.trim(rawTicket);
        if (StrUtil.isBlank(ticket)) {
            throw new IllegalArgumentException("票据不能为空");
        }
        WechatLoginTicket record = wechatTicketMapper.selectByTicket(ticket);
        if (record == null || Instant.now().isAfter(record.getExpiresAt())) {
            return new WechatStatusResponse("EXPIRED", null, null);
        }
        if (!"CONFIRMED".equals(record.getStatus()) || record.getUserId() == null) {
            return new WechatStatusResponse("PENDING", null, null);
        }
        UserInfo user = userService.findById(record.getUserId());
        if (user == null) {
            return new WechatStatusResponse("EXPIRED", null, null);
        }
        wechatTicketMapper.deleteByTicket(ticket);
        return new WechatStatusResponse("CONFIRMED", jwtUtil.createToken(user.id()), user);
    }

    /**
     * 演示模式：模拟微信扫码并确认
     */
    public void mockConfirm(String rawTicket) {
        if (!mockMode) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "演示模式未启用");
        }
        UserInfo user = userService.findOrCreateWechatUser(MOCK_OPENID, "微信演示用户");
        confirmTicket(rawTicket, user.id());
    }

    /**
     * 真实模式：微信回调，用 code 换取 openid 并完成登录
     */
    public UserInfo handleCallback(String code, String state) {
        if (!enabled || mockMode) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "微信登录未启用");
        }
        if (StrUtil.isBlank(code) || StrUtil.isBlank(state)) {
            throw new IllegalArgumentException("微信回调参数不完整");
        }
        String url = "https://api.weixin.qq.com/sns/oauth2/access_token?appid=" + appid
                + "&secret=" + secret + "&code=" + code + "&grant_type=authorization_code";
        String body = HttpUtil.get(url, 10000);
        JSONObject tokenResponse = JSONUtil.parseObj(body);
        if (tokenResponse.containsKey("errcode")) {
            log.warn("微信 code 换取 openid 失败：{}", tokenResponse.getStr("errmsg"));
            throw new IllegalArgumentException("微信登录失败，请重试");
        }
        String openid = tokenResponse.getStr("openid");
        if (StrUtil.isBlank(openid)) {
            throw new IllegalArgumentException("微信登录失败，未获取到用户标识");
        }
        UserInfo user = userService.findOrCreateWechatUser(openid, null);
        confirmTicket(state, user.id());
        return user;
    }

    private void confirmTicket(String rawTicket, long userId) {
        String ticket = StrUtil.trim(rawTicket);
        int updated = wechatTicketMapper.confirm(ticket, userId);
        if (updated == 0) {
            throw new IllegalArgumentException("二维码已过期，请刷新后重试");
        }
    }

    private String buildAuthorizeUrl(String ticket) {
        if (StrUtil.isBlank(appid) || StrUtil.isBlank(redirectUri)) {
            throw new IllegalStateException("微信登录尚未配置完成");
        }
        return "https://open.weixin.qq.com/connect/qrconnect?appid=" + appid
                + "&redirect_uri=" + URLEncoder.encode(redirectUri, StandardCharsets.UTF_8)
                + "&response_type=code&scope=snsapi_login&state=" + ticket + "#wechat_redirect";
    }
}
