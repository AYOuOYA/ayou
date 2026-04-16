package com.business.emailbusiness.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import javax.persistence.*;
import java.io.Serializable;
import java.util.Date;

/**
 * 收件箱邮件实体类 - 已实现商机自动归属关联
 */
@Data
@Entity
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "inbox_email")
public class InboxEmail implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * ⭐ 核心关联：识别后归属的商机ID
     * 类型统一修改为 Long 以匹配数据库字段及商机表主键
     */
    @Column(name = "opportunity_id")
    private Long opportunityId;

    /**
     * 邮件指纹 Message-ID (防止重复入库)
     */
    @Column(unique = true, length = 255)
    private String messageId;

    /**
     * ⭐ 协议字段：回复对象的 Message-ID
     * 系统根据此字段查找父邮件，从而自动继承原邮件的 opportunityId
     */
    @Column(name = "in_reply_to", length = 255)
    private String inReplyTo;

    @Column(name = "from_email", nullable = false)
    private String fromEmail;

    @Column(name = "from_name")
    private String fromName;

    @Transient
    private String contactAlias;

    @Column(name = "to_email", nullable = false)
    private String toEmail;

    @Column(nullable = false, length = 500)
    private String subject;

    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String content;

    @Column(length = 500)
    private String snippet;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "send_time", nullable = false)
    private Date sendTime;

    @Builder.Default
    @Column(name = "is_read", nullable = false)
    private Boolean isRead = false;

    @Builder.Default
    @Column(name = "is_starred", nullable = false)
    private Boolean isStarred = false;

    @Builder.Default
    @Column(name = "deleted_status", nullable = false)
    private Integer deletedStatus = 0;

    @Column(columnDefinition = "TEXT")
    private String attachments;

    @Builder.Default
    @Column(name = "has_attachments")
    private Boolean hasAttachments = false;
}