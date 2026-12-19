package com.zc.antifraud.sms.mapper;

import com.zc.antifraud.sms.entity.SmsCode;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 短信验证码表数据访问
 */
@Mapper
public interface SmsCodeMapper {

    /**
     * 根据手机号查询当前有效的验证码记录（只保存验证码哈希）
     *
     * @param phone 手机号
     * @return 验证码记录，不存在时返回 null
     */
    SmsCode selectByPhone(@Param("phone") String phone);

    /**
     * 新增或更新验证码记录：同一手机号重复发送时覆盖旧验证码、过期时间和发送时间，并重置尝试次数
     *
     * @param code 验证码记录
     * @return 影响行数
     */
    int upsert(SmsCode code);

    /**
     * 验证码校验失败时累加尝试次数
     *
     * @param phone 手机号
     * @return 影响行数
     */
    int incrementAttempts(@Param("phone") String phone);

    /**
     * 删除指定手机号的验证码记录，验证码校验成功后调用，避免重复使用
     *
     * @param phone 手机号
     * @return 影响行数
     */
    int deleteByPhone(@Param("phone") String phone);
}
