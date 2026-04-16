package com.business.emailbusiness.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.io.Serializable;
import java.util.Date;

/**
 * 邮件表实体类（业务/商机相关）
 */
@Data
@TableName("email")
public class Email implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long senderId;     // 发件人用户ID
    private Long recipientId;  // 收件人用户ID
    private String title;      // 标题

    @TableField(updateStrategy = FieldStrategy.NOT_EMPTY)
    private String content;    // 正文内容

    /** 商机等级：0-无，1-低，2-中，3-高 */
    private Integer businessLevel;

    /** 是否收藏：0-否，1-是 */
    private Integer isCollect;

    /** 状态：0-未读，1-已读，2-已删除 */
    private Integer status;

    /** 是否有附件：0-否，1-是 */
    private Integer hasAttachment;

    private String attachmentName; // 附件名

    /** 发送时间 */
    private Date sendTime;

    /** 创建时间 (自动填充) */
    @TableField(fill = FieldFill.INSERT)
    private Date createTime;

    /** 更新时间 (自动填充) */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;
}