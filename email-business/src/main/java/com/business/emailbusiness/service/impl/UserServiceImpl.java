package com.business.emailbusiness.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.business.emailbusiness.entity.User;
import com.business.emailbusiness.mapper.UserMapper;
import com.business.emailbusiness.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;
import org.springframework.util.StringUtils;

/**
 * 用户服务实现类 - 已增强多用户邮箱动态绑定支持
 */
@Slf4j
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    // 盐值：用于增强 MD5 加密的安全性
    private static final String SALT = "EMAIL_BUSINESS_9527";

    /**
     * 修改密码逻辑
     */
    @Override
    public boolean updatePassword(Long userId, String oldPwd, String newPwd) {
        User user = this.getById(userId);
        if (user == null) {
            log.error("修改密码失败：用户ID {} 不存在", userId);
            return false;
        }

        String oldMd5 = DigestUtils.md5DigestAsHex((oldPwd + SALT).getBytes());
        if (!user.getPassword().equals(oldMd5)) {
            log.warn("修改密码失败：原密码校验不通过 -> 用户ID: {}", userId);
            return false;
        }

        String newMd5 = DigestUtils.md5DigestAsHex((newPwd + SALT).getBytes());
        user.setPassword(newMd5);

        log.info("用户密码修改成功 -> 用户ID: {}", userId);
        return this.updateById(user);
    }

    /**
     * 用户注册逻辑
     * 已更新：支持保存 emailPassword (邮箱授权码)
     */
    @Override
    public boolean register(User user) {
        // 1. 基础校验
        if (user == null || !StringUtils.hasText(user.getUsername()) || !StringUtils.hasText(user.getPassword())) {
            return false;
        }

        // 2. 唯一性校验
        if (checkUsernameExists(user.getUsername()) || checkEmailExists(user.getEmail())) {
            log.warn("注册失败：用户名或邮箱已存在 -> {}", user.getUsername());
            return false;
        }

        // 3. 系统登录密码加密 (MD5 + Salt)
        String md5Password = DigestUtils.md5DigestAsHex((user.getPassword() + SALT).getBytes());
        user.setPassword(md5Password);

        // 注意：emailPassword (邮箱授权码) 通常不进行 MD5 加密，
        // 因为连接 IMAP/SMTP 服务器时需要使用原文。

        log.info("新用户注册: {}", user.getUsername());
        return this.save(user);
    }

    /**
     * 用户登录逻辑
     * 已更新：登录成功后保留 emailPassword 字段，用于后续收发邮件
     */
    @Override
    public User login(String account, String password) {
        if (!StringUtils.hasText(account) || !StringUtils.hasText(password)) {
            return null;
        }

        // 1. 加密匹配
        String md5Password = DigestUtils.md5DigestAsHex((password + SALT).getBytes());

        // 2. 查询数据库
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.and(i -> i.eq(User::getUsername, account).or().eq(User::getEmail, account))
                .eq(User::getPassword, md5Password);

        User user = this.getOne(wrapper);

        if (user != null) {
            log.info("用户登录成功: {}", account);

            // ⭐ 核心改动：
            // 抹除系统登录密码以防泄露，但必须保留 emailPassword，
            // 否则后端后续无法从 Session 的 User 对象中获取授权码去收发邮件。
            user.setPassword(null);

            return user;
        }

        log.warn("登录尝试失败: {}", account);
        return null;
    }

    @Override
    public boolean checkEmailExists(String email) {
        if (!StringUtils.hasText(email)) return false;
        return this.count(new LambdaQueryWrapper<User>().eq(User::getEmail, email)) > 0;
    }

    @Override
    public boolean checkUsernameExists(String username) {
        if (!StringUtils.hasText(username)) return false;
        return this.count(new LambdaQueryWrapper<User>().eq(User::getUsername, username)) > 0;
    }
}