package com.zc.antifraud.wechat.controller;

import com.zc.antifraud.wechat.vo.WechatConfigResponse;
import com.zc.antifraud.wechat.vo.WechatQrResponse;
import com.zc.antifraud.wechat.vo.WechatStatusResponse;
import com.zc.antifraud.wechat.vo.WechatTicketRequest;
import com.zc.antifraud.wechat.service.WechatService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * 微信扫码登录接口（无需登录即可访问，前端当前暂不显示入口）
 */
@RestController
@RequestMapping("/auth/wechat")
@Slf4j
public class WechatController {

    @Resource
    private WechatService wechatService;

    @GetMapping("/config")
    public WechatConfigResponse config() {
        return wechatService.config();
    }

    @PostMapping("/ticket")
    public WechatQrResponse createTicket() {
        return wechatService.createTicket();
    }

    @GetMapping("/status")
    public WechatStatusResponse status(@RequestParam String ticket) {
        return wechatService.status(ticket);
    }

    /**
     * 仅演示模式可用，用于本地模拟扫码确认
     */
    @PostMapping("/mock-confirm")
    public boolean mockConfirm(@RequestBody WechatTicketRequest request) {
        wechatService.mockConfirm(request.ticket());
        return true;
    }

    /**
     * 微信开放平台授权回调：完成登录后跳回前端，由前端轮询票据获取 token
     */
    @GetMapping("/callback")
    public ResponseEntity<Void> callback(@RequestParam(required = false) String code,
                                         @RequestParam(required = false) String state) {
        String location = "/login?wechatTicket=" + (state == null ? "" : state);
        try {
            wechatService.handleCallback(code, state);
        } catch (ResponseStatusException e) {
            log.warn("微信回调失败：{}", e.getReason());
            location = "/login?wechatError=" + e.getStatusCode().value();
        } catch (Exception e) {
            log.warn("微信回调失败：{}", e.getMessage());
            location = "/login?wechatError=1";
        }
        return ResponseEntity.status(HttpStatus.FOUND).header(HttpHeaders.LOCATION, location).build();
    }
}
