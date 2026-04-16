package com.business.emailbusiness.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.business.emailbusiness.entity.User;

/**
 * 用户服务接口
 */
public interface UserService extends IService<User> {
    /**
     * 用户注册（含加密逻辑）
     */
    boolean register(User user);

    /**
     * 用户登录（支持用户名或邮箱登录）
     */
    User login(String account, String password);

    /**
     * 校验邮箱唯一性
     */
    boolean checkEmailExists(String email);

    /**
     * 校验用户名唯一性
     */
    boolean checkUsernameExists(String username);
    // 在 UserService.java 中添加
    boolean updatePassword(Long userId, String oldPwd, String newPwd);
}