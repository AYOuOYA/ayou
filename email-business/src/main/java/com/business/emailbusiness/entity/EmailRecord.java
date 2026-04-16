package com.business.emailbusiness.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.io.Serializable;
import java.util.Date;

/**
 * 邮件发送记录实体类 - 已实现商机物理关联
 */
@Data
@TableName("email_record")
public class EmailRecord implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * ⭐ 核心关联：所属商机ID
     * 类型统一修改为 Long 以匹配数据库 bigint 类型
     */
    @TableField("opportunity_id")
    private Long opportunityId;

    /**
     * ⭐ 协议字段：本邮件的唯一 Message-ID (发送成功后存入)
     */
    @TableField("message_id")
    private String messageId;

    /**
     * ⭐ 协议字段：回复的哪一封邮件的 Message-ID
     * 用于追踪会话链条
     */
    @TableField("in_reply_to")
    private String inReplyTo;

    private String sender;
    private String recipient;
    private String subject;
    private String content;
    private String contentType;
    private String attachmentPath;

    @TableField(fill = FieldFill.INSERT) // 建议增加自动填充
    private Date sendTime;

    private String status;
    private String errorMsg;

    @TableField("deleted_status")
    private Integer deletedStatus = 0;
}