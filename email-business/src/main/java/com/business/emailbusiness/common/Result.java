package com.business.emailbusiness.common;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 企业级通用返回结果类
 * 优化点：支持链式编程、泛型规范、多场景静态方法
 *
 * @param <T> 返回数据类型
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Result<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 状态码：200-成功，500-系统异常，400-业务/参数错误，401-未登录/授权
     */
    private Integer code;

    /**
     * 返回信息描述
     */
    private String msg;

    /**
     * 返回的核心业务数据
     */
    private T data;

    /**
     * 成功返回 - 仅状态码
     */
    public static <T> Result<T> success() {
        return Result.<T>builder()
                .code(200)
                .msg("操作成功")
                .build();
    }

    /**
     * 成功返回 - 带数据
     */
    public static <T> Result<T> success(T data) {
        return Result.<T>builder()
                .code(200)
                .msg("操作成功")
                .data(data)
                .build();
    }

    /**
     * 成功返回 - 自定义消息和数据
     */
    public static <T> Result<T> success(String msg, T data) {
        return Result.<T>builder()
                .code(200)
                .msg(msg)
                .data(data)
                .build();
    }

    /**
     * 业务失败 - 自定义错误消息 (默认500)
     */
    public static <T> Result<T> fail(String msg) {
        return Result.<T>builder()
                .code(500)
                .msg(msg)
                .build();
    }

    /**
     * 系统异常 - 指定错误码和消息
     */
    public static <T> Result<T> fail(Integer code, String msg) {
        return Result.<T>builder()
                .code(code)
                .msg(msg)
                .build();
    }

    /**
     * 参数校验失败 (默认400)
     */
    public static <T> Result<T> paramError(String msg) {
        return Result.<T>builder()
                .code(400)
                .msg(msg)
                .build();
    }

    /**
     * 权限不足 (默认401)
     */
    public static <T> Result<T> unauthorized(String msg) {
        return Result.<T>builder()
                .code(401)
                .msg(msg)
                .build();
    }
}