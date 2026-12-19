package com.zc.antifraud.auth.mapper;

import com.zc.antifraud.auth.entity.AppUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 用户表数据访问
 */
@Mapper
public interface UserMapper {

    /**
     * 根据用户名查询用户
     *
     * @param username 用户名
     * @return 用户信息，不存在时返回 null
     */
    AppUser selectByUsername(@Param("username") String username);

    /**
     * 根据用户 ID 查询用户
     *
     * @param id 用户 ID
     * @return 用户信息，不存在时返回 null
     */
    AppUser selectById(@Param("id") long id);

    /**
     * 根据手机号查询用户
     *
     * @param phone 手机号
     * @return 用户信息，不存在时返回 null
     */
    AppUser selectByPhone(@Param("phone") String phone);

    /**
     * 根据微信 openid 查询用户
     *
     * @param openid 微信 openid
     * @return 用户信息，不存在时返回 null
     */
    AppUser selectByWechatOpenid(@Param("openid") String openid);

    /**
     * 统计指定手机号对应的用户数量，用于判断手机号是否已注册
     *
     * @param phone 手机号
     * @return 用户数量
     */
    Long countByPhone(@Param("phone") String phone);

    /**
     * 插入用户，数据库生成的主键会回填到 user.id
     *
     * @param user 待插入的用户信息
     * @return 影响行数
     */
    int insert(AppUser user);
}
