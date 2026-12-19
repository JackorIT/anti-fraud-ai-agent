package com.zc.antifraud.wechat.mapper;

import com.zc.antifraud.wechat.entity.WechatLoginTicket;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 微信登录票据表数据访问
 */
@Mapper
public interface WechatTicketMapper {

    /**
     * 新建扫码登录票据，初始状态为待确认
     *
     * @param ticket 票据信息
     * @return 影响行数
     */
    int insert(WechatLoginTicket ticket);

    /**
     * 根据票据查询扫码登录状态
     *
     * @param ticket 票据字符串
     * @return 票据信息，不存在时返回 null
     */
    WechatLoginTicket selectByTicket(@Param("ticket") String ticket);

    /**
     * 将待确认且未过期的票据标记为已确认，并绑定登录用户
     *
     * @param ticket 票据字符串
     * @param userId 已登录用户 ID
     * @return 影响行数，0 表示票据不存在、已确认或已过期
     */
    int confirm(@Param("ticket") String ticket, @Param("userId") Long userId);

    /**
     * 删除已使用的票据
     *
     * @param ticket 票据字符串
     * @return 影响行数
     */
    int deleteByTicket(@Param("ticket") String ticket);
}
