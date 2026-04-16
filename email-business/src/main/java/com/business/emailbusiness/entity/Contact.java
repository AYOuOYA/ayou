package com.business.emailbusiness.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("contact")
public class Contact {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String name;
    private String title;
    private String company;
    private String email;

    /**
     * 商机画像标签
     */
    private String tags;

    /**
     * ⭐ 星标联系人标识
     * 当此值为 true 时，该联系人发来的新邮件应自动标记为 isStarred = true
     */
    private Boolean isStarred;

    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}