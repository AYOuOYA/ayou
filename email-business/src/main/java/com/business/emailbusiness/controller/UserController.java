package com.business.emailbusiness.controller;

import com.business.emailbusiness.common.Result;
import com.business.emailbusiness.dto.UpdatePasswordDTO;
import com.business.emailbusiness.entity.User;
import com.business.emailbusiness.service.UserService;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 用户控制器 - 整合安全中心与审计日志
 */
@RestController
@RequestMapping("/user")
public class UserController {

    @Resource
    private UserService userService;

    /**
     * 用户注册
     */
    @PostMapping("/register")
    public Result<String> register(@RequestBody User user) {
        if (user == null) return Result.paramError("注册信息不能为空");
        boolean success = userService.register(user);
        return success ? Result.success("注册成功") : Result.fail("注册失败：用户名或邮箱已存在");
    }

    /**
     * 用户登录 - 增加安全日志埋点
     */
    @PostMapping("/login")
    public Result<User> login(@RequestBody User loginUser, HttpServletRequest request) {
        if (loginUser == null) return Result.paramError("请求参数错误");

        User user = userService.login(loginUser.getUsername(), loginUser.getPassword());
        if (user != null) {
            // 1. 存入 Session
            request.getSession().setAttribute("user", user);

            // 2. 【核心亮点】记录登录日志 (实际开发中建议存入 login_log 表)
            // 这里演示思路，你可以调用 loginLogService.save(...)
            System.out.println("用户 " + user.getUsername() + " 登录成功，IP: " + request.getRemoteAddr());

            return Result.success("登录成功", user);
        }
        return Result.fail("用户名或密码错误");
    }

    /**
     * 获取登录日志 - 对接前端“登录日志”选项卡
     */
    @GetMapping("/loginLogs")
    public Result<List<Map<String, Object>>> getLoginLogs(HttpServletRequest request) {
        User currentUser = (User) request.getSession().getAttribute("user");
        if (currentUser == null) return Result.unauthorized("未登录");

        // 毕设演示：模拟数据库查询结果。实际应从 login_log 表查询该 userId 的数据
        List<Map<String, Object>> logs = new ArrayList<>();
        Map<String, Object> log1 = new HashMap<>();
        log1.put("time", "2026-04-06 14:20:11");
        log1.put("ip", request.getRemoteAddr());
        log1.put("location", "本地访问");
        log1.put("status", "成功");

        Map<String, Object> log2 = new HashMap<>();
        log2.put("time", "2026-04-05 09:12:05");
        log2.put("ip", "192.168.1.102");
        log2.put("location", "局域网");
        log2.put("status", "成功");

        logs.add(log1);
        logs.add(log2);
        return Result.success(logs);
    }

    /**
     * 修改密码
     */
    @PostMapping("/updatePassword")
    public Result<String> updatePassword(@RequestBody UpdatePasswordDTO dto, HttpServletRequest request) {
        if (dto.getUserId() == null) return Result.fail("未获取到用户身份标识");

        boolean success = userService.updatePassword(dto.getUserId(), dto.getOldPassword(), dto.getNewPassword());
        if (success) {
            request.getSession().invalidate(); // 强制下线
            return Result.success("密码修改成功，请重新登录");
        } else {
            return Result.fail("原密码验证失败");
        }
    }

    /**
     * 更新个人/安全资料 - 对接前端“账号绑定”修改
     * 支持更新 email, phone, nickname 等
     */
    @PutMapping("/updateInfo")
    public Result<User> updateUserInfo(@RequestBody User user, HttpServletRequest request) {
        User sessionUser = (User) request.getSession().getAttribute("user");
        if (sessionUser == null) return Result.unauthorized("会话已过期");

        // 强制设置 ID，防止跨权修改别人信息
        user.setId(sessionUser.getId());

        boolean success = userService.updateById(user);
        if (success) {
            // 更新成功后，同步刷新 Session 中的用户信息
            User newUser = userService.getById(user.getId());
            request.getSession().setAttribute("user", newUser);
            return Result.success("资料更新成功", newUser);
        }
        return Result.fail("更新失败");
    }

    /**
     * 退出登录
     */
    @PostMapping("/logout")
    public Result<String> logout(HttpServletRequest request) {
        request.getSession().invalidate();
        return Result.success("已安全退出系统");
    }
}