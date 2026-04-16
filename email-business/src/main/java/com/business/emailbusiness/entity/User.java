package com.business.emailbusiness.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.io.Serializable;
import java.util.Date;

/**
 * 用户表实体类
 * 已更新：增加了邮箱配置字段，用于支持多用户收发邮件隔离
 */
@Data
@TableName("user")
public class User implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 登录账号 */
    private String username;

    /** 系统登录密码 */
    private String password;

    /** * 用户主邮箱
     * 用于收发邮件的账号 (例如: example@qq.com)
     */
    private String email;

    /** * 邮箱授权码
     * 注意：这不是登录密码，是 QQ/网易邮箱开启 SMTP/IMAP 后生成的 16 位授权码
     */
    private String emailPassword;

    /** 用户昵称 */
    private String nickname;

    /** 创建时间 (自动填充) */
    @TableField(fill = FieldFill.INSERT)
    private Date createTime;

    /** 更新时间 (自动填充) */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;
}