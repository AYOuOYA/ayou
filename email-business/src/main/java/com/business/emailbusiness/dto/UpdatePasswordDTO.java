package com.business.emailbusiness.dto;

import lombok.Data;

@Data
public class UpdatePasswordDTO {
    private Long userId;     // 新增：用于精确定位用户
    private String oldPassword;
    private String newPassword;
}