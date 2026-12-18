package com.zc.antifraud.auth.mapper;

import com.zc.antifraud.auth.entity.AppUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 用户表数据访问
 */
@Mapper
public interface UserMapper {

    AppUser selectByUsername(@Param("username") String username);

    AppUser selectById(@Param("id") long id);

    AppUser selectByPhone(@Param("phone") String phone);

    AppUser selectByWechatOpenid(@Param("openid") String openid);

    Long countByPhone(@Param("phone") String phone);

    int insert(AppUser user);
}
