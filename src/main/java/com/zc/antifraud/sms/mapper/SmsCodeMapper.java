package com.zc.antifraud.sms.mapper;

import com.zc.antifraud.sms.entity.SmsCode;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 短信验证码表数据访问
 */
@Mapper
public interface SmsCodeMapper {

    SmsCode selectByPhone(@Param("phone") String phone);

    int upsert(SmsCode code);

    int incrementAttempts(@Param("phone") String phone);

    int deleteByPhone(@Param("phone") String phone);
}
