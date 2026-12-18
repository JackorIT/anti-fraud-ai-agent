package com.zc.antifraud.wechat.mapper;

import com.zc.antifraud.wechat.entity.WechatLoginTicket;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 微信登录票据表数据访问
 */
@Mapper
public interface WechatTicketMapper {

    int insert(WechatLoginTicket ticket);

    WechatLoginTicket selectByTicket(@Param("ticket") String ticket);

    int confirm(@Param("ticket") String ticket, @Param("userId") Long userId);

    int deleteByTicket(@Param("ticket") String ticket);
}
