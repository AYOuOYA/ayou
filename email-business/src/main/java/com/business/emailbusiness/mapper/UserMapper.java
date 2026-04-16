package com.business.emailbusiness.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.emailbusiness.entity.User;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户表 Mapper 接口
 * SQL 实现已迁移至 resources/mapper/UserMapper.xml
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {

    /**
     * 根据用户名查询用户（登录/查重）
     * 对应 XML 中的 id="selectByUsername"
     */
    User selectByUsername(String username);

    /**
     * 根据邮箱查询用户（注册校验）
     * 对应 XML 中的 id="selectByEmail"
     */
    User selectByEmail(String email);
}