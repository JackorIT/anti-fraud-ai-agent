package com.zc.antifraud.sms.controller;

import com.zc.antifraud.sms.service.SmsService;
import com.zc.antifraud.sms.vo.SmsSendRequest;
import com.zc.antifraud.sms.vo.SmsSendResult;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 短信验证码接口（后端保留，前端暂未开放）
 */
@RestController
@RequestMapping("/auth/sms")
public class SmsController {

    @Resource
    private SmsService smsService;

    @PostMapping("/send")
    public SmsSendResult sendSmsCode(@RequestBody SmsSendRequest request) {
        return smsService.sendCode(request.phone());
    }
}
